package com.tacz.guns.resource;

import com.google.gson.JsonParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.Resource;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

class GunPackInvalidPathTest {
    @TempDir Path temp;

    private static final String LEGACY = """
            {"type":"minecraft:crafting_shaped","result":{"item":"minecraft:stick"}}
            """;
    private static final String CURRENT = """
            {"type":"minecraft:crafting_shaped","result":{"id":"minecraft:diamond"}}
            """;
    private static final String META = """
            {"namespace":"ww","overlays":{"entries":[{"directory":"compat","minecraft":"[26.2]"}]}}
            """;

    @ParameterizedTest(name = "mixedValidAndInvalidPathsSurviveLegacyRecipeEnumeration [{index}] archive={0}")
    @ValueSource(booleans = {false, true})
    void mixedValidAndInvalidPathsSurviveLegacyRecipeEnumeration(boolean archive) throws Exception {
        Map<String, String> files = new LinkedHashMap<>();
        files.put("gunpack.meta.json", META);
        files.put("data/ww/recipes/bayonet_m1930.json", LEGACY);
        // This is the invalid name from the reported crash; it must not be renamed
        // into a competing ID or abort enumeration of its valid sibling.
        files.put("data/ww/recipes/bayonet_m1930 - Copy.json", LEGACY);
        files.put("data/ww/recipes/nested/good.json", LEGACY);
        files.put("data/ww/recipes/nested/Bad Dir/valid.json", LEGACY);
        files.put("data/ww/recipes/collision.json", LEGACY);
        files.put("data/ww/recipes/gunsmith.json", "{\"type\":\"tacz:gun_smith_table_crafting\"}");
        files.put("data/ww/recipe/current.json", CURRENT);
        files.put("data/ww/recipe/collision.json", CURRENT);
        files.put("data/ww/recipe/Invalid.json", CURRENT);
        files.put("compat/data/ww/recipes/overlay.json", LEGACY);
        files.put("compat/data/ww/recipes/Bayonet_m1930.json", LEGACY.replace("minecraft:stick", "minecraft:coal"));
        files.put("compat/data/ww/recipe/Bad Name.json", CURRENT);
        files.put("data/Bad Namespace/recipes/other.json", LEGACY);
        files.put("data/stable_ns/recipe/other.json", CURRENT);
        files.put("data/readme.txt", "not a namespace");
        files.put("assets/readme.txt", "not a namespace");
        files.put("assets/ww/models/good.json", "good model");
        files.put("assets/ww/models/Bad Model.json", "bad model");
        files.put("assets/Bad_Name/models/other.json", "bad namespace");
        files.put("assets/stable_ns/models/other.json", "other model");
        Path path = createPack(archive, "mixed", files);

        var meta = GunPackLoader.readMeta(path);
        var overlays = GunPackOverlayResolver.resolve(meta, GunPackVersions.Version.parse("26.2"));
        assertEquals(List.of("compat"), overlays);
        Path second = createPack(archive, "second", Map.of(
                "data/ww/recipes/another.json", LEGACY,
                "assets/ww/models/from_second.json", "second model"));
        PackResources pack = openPacks(List.of(new GunPackLoader.GunPack(path, meta.getName(), overlays),
                new GunPackLoader.GunPack(second, "ww")));
        try (var manager = new MultiPackResourceManager(PackType.SERVER_DATA, List.of(pack))) {
            assertEquals(Set.of("ww", "stable_ns"), pack.getNamespaces(PackType.SERVER_DATA));
            assertEquals(Set.of("ww", "stable_ns"), pack.getNamespaces(PackType.CLIENT_RESOURCES));
            assertEquals(Set.of("ww", "stable_ns"), manager.getNamespaces());
            assertTrue(list(pack, PackType.SERVER_DATA, "Bad Namespace", "recipes").isEmpty());

            Map<Identifier, Resource> recipes = manager.listResources("recipe", id -> true);
            assertEquals(ids("ww:recipe/current.json", "ww:recipe/collision.json", "ww:recipe/another.json",
                    "ww:recipe/bayonet_m1930.json", "ww:recipe/nested/good.json", "ww:recipe/overlay.json",
                    "stable_ns:recipe/other.json"), recipes.keySet());
            assertEquals(ids("ww:recipe/nested/good.json"), manager.listResources("recipe/nested", id -> true).keySet());
            assertEquals(CURRENT, read(recipes.get(Identifier.parse("stable_ns:recipe/other.json"))));
            assertEquals(CURRENT, read(manager.getResource(Identifier.parse("stable_ns:recipe/other.json")).orElseThrow()));
            assertEquals(CURRENT, read(recipes.get(Identifier.parse("ww:recipe/collision.json"))));
            assertEquals(CURRENT, read(manager.getResource(Identifier.parse("ww:recipe/collision.json")).orElseThrow()));
            for (String name : List.of("bayonet_m1930", "nested/good", "overlay", "another")) {
                Identifier id = Identifier.parse("ww:recipe/" + name + ".json");
                String fromList = read(recipes.get(id));
                assertEquals(fromList, read(manager.getResource(id).orElseThrow()));
                var result = JsonParser.parseString(fromList).getAsJsonObject().getAsJsonObject("result");
                assertEquals("minecraft:stick", result.get("id").getAsString());
                assertFalse(result.has("item"));
            }
            assertTrue(manager.getResource(Identifier.parse("ww:recipe/gunsmith.json")).isEmpty());

            Map<Identifier, IoSupplier<InputStream>> plural = list(pack, PackType.SERVER_DATA, "ww", "recipes");
            assertEquals(ids("ww:recipes/bayonet_m1930.json", "ww:recipes/nested/good.json",
                    "ww:recipes/collision.json", "ww:recipes/gunsmith.json", "ww:recipes/overlay.json",
                    "ww:recipes/another.json"), plural.keySet());
            assertEquals(LEGACY, read(plural.get(Identifier.parse("ww:recipes/bayonet_m1930.json"))));
            var models = list(pack, PackType.CLIENT_RESOURCES, "ww", "models");
            assertEquals(ids("ww:models/good.json", "ww:models/from_second.json"), models.keySet());
            assertEquals("good model", read(models.get(Identifier.parse("ww:models/good.json"))));
            assertEquals("second model", read(models.get(Identifier.parse("ww:models/from_second.json"))));
        }
        if (archive) {
            try (var zip = new java.util.zip.ZipFile(path.toFile())) {
                var original = zip.getEntry("data/ww/recipes/bayonet_m1930 - Copy.json");
                assertNotNull(original);
                try (var in = zip.getInputStream(original)) {
                    assertEquals(LEGACY, new String(in.readAllBytes(), StandardCharsets.UTF_8));
                }
            }
        } else {
            assertEquals(LEGACY, Files.readString(path.resolve("data/ww/recipes/bayonet_m1930 - Copy.json")));
        }
    }

    @ParameterizedTest(name = "preservesClientNamespaceFallbackWhenDataDirectoryIsMissing [{index}] archive={0}")
    @ValueSource(booleans = {false, true})
    void preservesClientNamespaceFallbackWhenDataDirectoryIsMissing(boolean archive) throws Exception {
        Path path = createPack(archive, "assets-only", Map.of(
                "assets/fixture/lang/en_us.json", "{\"key\":\"value\"}",
                "assets/Bad_Name/lang/en_us.json", "{}"));
        try (PackResources pack = openPack(path, "fixture", List.of())) {
            assertEquals(Set.of("fixture"), pack.getNamespaces(PackType.CLIENT_RESOURCES));
            assertEquals(Set.of("fixture"), pack.getNamespaces(PackType.SERVER_DATA));
            assertEquals("{\"key\":\"value\"}", read(pack.getResource(PackType.SERVER_DATA,
                    Identifier.parse("fixture:lang/en_us.json"))));
        }
    }

    @ParameterizedTest(name = "existingDataDirectoryDoesNotFallBackJustBecauseItsNamespacesAreInvalid [{index}] archive={0}")
    @ValueSource(booleans = {false, true})
    void existingDataDirectoryDoesNotFallBackJustBecauseItsNamespacesAreInvalid(boolean archive) throws Exception {
        Path path = createPack(archive, "invalid-data", Map.of(
                "assets/fixture/lang/en_us.json", "{}",
                "data/Bad_Name/recipe/good.json", CURRENT));
        try (PackResources pack = openPack(path, "fixture", List.of())) {
            assertEquals(Set.of("fixture"), pack.getNamespaces(PackType.CLIENT_RESOURCES));
            assertTrue(pack.getNamespaces(PackType.SERVER_DATA).isEmpty());
        }
    }

    @ParameterizedTest(name = "rootListingAndCallbackErrorsKeepTheirExistingSemantics [{index}] archive={0}")
    @ValueSource(booleans = {false, true})
    void rootListingAndCallbackErrorsKeepTheirExistingSemantics(boolean archive) throws Exception {
        Map<String, String> files = new LinkedHashMap<>();
        files.put("data/ww/index/good.json", "good");
        files.put("data/ww/index/Bad Name.json", "bad");
        files.put("data/ww/index/clash/name.json", "valid slash");
        files.put("data/ww/other/file.json", "other");
        // A literal backslash is legal in ZIP/Unix filenames, but not in resource IDs.
        if (archive || FileSystems.getDefault().getSeparator().equals("/")) {
            files.put("data/ww/index/bad\\only.json", "bad slash");
            files.put("data/ww/index/clash\\name.json", "conflicting bad slash");
            files.put("data/bad\\namespace/index/good.json", "bad namespace");
        }
        Path path = createPack(archive, "root", files);
        try (PackResources pack = openPack(path, "ww", List.of())) {
            assertEquals(Set.of("ww"), pack.getNamespaces(PackType.SERVER_DATA));
            var listed = list(pack, PackType.SERVER_DATA, "ww", "");
            assertEquals(ids("ww:index/good.json", "ww:index/clash/name.json", "ww:other/file.json"), listed.keySet());
            assertEquals("valid slash", read(listed.get(Identifier.parse("ww:index/clash/name.json"))));
            assertEquals("valid slash", read(pack.getResource(PackType.SERVER_DATA, Identifier.parse("ww:index/clash/name.json"))));
            assertTrue(list(pack, PackType.SERVER_DATA, ".", "").isEmpty());
            assertTrue(list(pack, PackType.SERVER_DATA, "..", "").isEmpty());
            assertTrue(list(pack, PackType.SERVER_DATA, "ww", "index/../other").isEmpty());
            var failure = new IllegalStateException("output failed");
            assertSame(failure, assertThrows(IllegalStateException.class, () ->
                    pack.listResources(PackType.SERVER_DATA, "ww", "index", (id, supplier) -> { throw failure; })));
        }
    }

    @ParameterizedTest(name = "directLookupsCannotTraverseOutOfTheLayer [{index}] archive={0}")
    @ValueSource(booleans = {false, true})
    void directLookupsCannotTraverseOutOfTheLayer(boolean archive) throws Exception {
        Path path = createPack(archive, "direct", Map.of(
                "gunpack.meta.json", META,
                "data/ww/recipe/good.json", CURRENT,
                "secret.json", "not a resource"));
        if (archive) {
            try (var fs = FileSystems.newFileSystem(path, Map.of());
                 var pack = new GunPackPathResources("direct", Component.literal("Direct"), fs.getPath("/"))) {
                assertSafeDirectLookups(pack);
            }
        } else {
            try (var pack = new GunPackPathResources("direct", Component.literal("Direct"), path)) {
                assertSafeDirectLookups(pack);
            }
        }
    }

    private static void assertSafeDirectLookups(GunPackPathResources pack) throws Exception {
        assertEquals(META, read(pack.getRootResource("gunpack.meta.json")));
        assertNotNull(pack.getResource(PackType.SERVER_DATA, Identifier.parse("ww:recipe/good.json")));
        assertNull(pack.getRootResource("..", "secret.json"));
        assertNull(pack.getRootResource("/secret.json"));
        assertNull(pack.getRootResource("data/ww/recipe/good.json"));
        assertNull(pack.getRootResource("data\\ww\\recipe\\good.json"));
        assertNull(pack.getResource(PackType.SERVER_DATA, Identifier.parse("ww:../../secret.json")));
    }

    private Path createPack(boolean archive, String name, Map<String, String> files) throws Exception {
        Path pack = temp.resolve(archive ? name + ".zip" : name);
        if (archive) {
            try (var zip = new ZipOutputStream(Files.newOutputStream(pack))) {
                for (var entry : files.entrySet()) {
                    // No explicit directory entries: exercise the ZIP filesystem's implicit directories.
                    zip.putNextEntry(new ZipEntry(entry.getKey()));
                    zip.write(entry.getValue().getBytes(StandardCharsets.UTF_8));
                    zip.closeEntry();
                }
            }
        } else {
            for (var entry : files.entrySet()) {
                Path target = pack.resolve(entry.getKey());
                Files.createDirectories(target.getParent());
                Files.writeString(target, entry.getValue(), StandardCharsets.UTF_8);
            }
        }
        return pack;
    }

    private static PackResources openPack(Path path, String name, List<String> overlays) {
        return openPacks(List.of(new GunPackLoader.GunPack(path, name, overlays)));
    }

    private static PackResources openPacks(List<GunPackLoader.GunPack> packs) {
        var info = new PackLocationInfo("fixture", Component.literal("Fixture"), PackSource.DEFAULT, Optional.empty());
        var supplier = GunPackLoader.supplier(null, packs);
        return supplier.openFull(info, null);
    }

    private static Map<Identifier, IoSupplier<InputStream>> list(PackResources pack, PackType type,
                                                                  String namespace, String directory) {
        Map<Identifier, IoSupplier<InputStream>> result = new HashMap<>();
        pack.listResources(type, namespace, directory,
                (id, supplier) -> assertNull(result.put(id, supplier), "duplicate: " + id));
        return result;
    }

    private static Set<Identifier> ids(String... ids) {
        return java.util.Arrays.stream(ids).map(Identifier::parse).collect(java.util.stream.Collectors.toSet());
    }

    private static String read(Resource resource) throws Exception {
        assertNotNull(resource);
        try (var stream = resource.open()) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String read(IoSupplier<InputStream> supplier) throws Exception {
        assertNotNull(supplier);
        try (var stream = supplier.get()) {
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
