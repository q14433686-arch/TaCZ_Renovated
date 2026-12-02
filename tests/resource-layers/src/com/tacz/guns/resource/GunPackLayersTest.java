package com.tacz.guns.resource;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tacz.guns.resource.filter.RecipeFilter;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.neoforged.fml.ModList;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

/** Exercises production aggregation and actual JDK ZIP mounts against small Minecraft/NeoForge stubs. */
public final class GunPackLayersTest {
    private static final String META = """
            {"namespace":"fixture","overlays":{"entries":[
              {"directory":"early","minecraft":"[1.21.1],[1.21.11]"},
              {"directory":"wrong","minecraft":"[1.21.1]"},
              {"directory":"late","minecraft":">=1.21.10 <1.22"}]}}
            """;
    private static final String VANILLA = """
            {"type":"minecraft:crafting_shaped", "key":{"I":{"item":"minecraft:iron_ingot"}},
             "result":{"item":"tacz:workbench_b", "nbt":{"BlockId":"fixture:table","shared":{"old":1,"both":"old"}},
             "components":{"minecraft:custom_data":{"shared":{"both":"new","modern":2}}}}}
            """;
    private static final String FILTER = "data/fixture/recipe_filters/default.json";
    private static final String TAG = "data/fixture/tacz_tags/attachments/scope.json";
    private static final PackLocationInfo INFO = new PackLocationInfo("fixture", Component.literal("Fixture"), PackSource.DEFAULT, Optional.empty());

    public static void main(String[] args) throws Exception {
        Path temp = Files.createTempDirectory("tacz-layer-test-");
        try {
            testDependenciesAndWarnings(temp);
            testSelectionsAndPaths(temp);
            testLayers(temp, false, false);
            testLayers(temp, false, true);
            testLayers(temp, true, false);
            testLayers(temp, true, true);
            testFilterRoundTrip();
            testLanguageRepair();
            System.out.println("Gun-pack layer, filter, recipe and language tests passed");
        } finally {
            try (var paths = Files.walk(temp)) {
                for (Path path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
            }
        }
    }

    private static void testDependenciesAndWarnings(Path temp) throws Exception {
        ModList.get().setVersion("tacz", "1.1.8+neoforge.1.21.11.R3");
        yes(GunPackLoader.dependenciesMatch(Map.of("tacz", ">=1.1.8"), false), "old minimum");
        no(GunPackLoader.dependenciesMatch(Map.of("tacz", ">=1.2"), false), "must not spoof 1.2");
        ModList.get().setVersion("tacz", "1.2.0+neoforge.1.21.11.R1");
        yes(GunPackLoader.dependenciesMatch(Map.of("tacz", ">=1.2"), false), "actual 1.2 accepted");
        no(GunPackLoader.dependenciesMatch(Map.of("tacz", "1.1.8"), false), "bare Fabric constraint is exact");
        no(GunPackLoader.dependenciesMatch(Map.of("not_installed", "*"), false), "missing mod");
        yes(GunPackLoader.dependenciesMatch(Map.of("lrtactical", "[0.3.0]"), false), "bundled version");
        no(GunPackLoader.dependenciesMatch(Map.of("lrtactical", ">=1"), false), "bundled version not TaCZ");
        yes(GunPackLoader.dependenciesMatch(Map.of("minecraft", "[1.21.1]"), true), "new meta advisory MC");
        no(GunPackLoader.dependenciesMatch(Map.of("minecraft", "[1.21.1]"), false), "legacy mandatory MC");
        yes(GunPackLoader.needsConversion("[1.21.1]", "1.21.11", List.of()), "warning mismatch");
        no(GunPackLoader.needsConversion("[1.21.1]", "1.21.11", List.of("compat")), "matching overlay suppresses warning");
        no(GunPackLoader.needsConversion("[1.21.11]", "1.21.11", List.of()), "matching version");

        Path legacy = temp.resolve("legacy-version");
        Files.createDirectories(legacy);
        yes(VersionChecker.match(legacy.toFile()), "missing legacy metadata");
        Files.writeString(legacy.resolve("pack.json"), "{\"dependencies\":{\"tacz\":\">=1.3\"}}");
        VersionChecker.clearCache();
        no(VersionChecker.match(legacy.toFile()), "legacy dependency mismatch");
        Files.writeString(legacy.resolve("pack.json"), "{\"dependencies\":{\"tacz\":\"[1.2\"}}");
        VersionChecker.clearCache();
        no(VersionChecker.match(legacy.toFile()), "invalid legacy metadata fails closed");
        Path zip = temp.resolve("legacy-version.zip");
        writeArchive(zip, Map.of("fixture/pack.json", "{\"dependencies\":{\"minecraft\":\"[1.21.1]\"}}"));
        try (ZipFile file = new ZipFile(zip.toFile())) {
            yes(VersionChecker.noneMatch(file, zip), "legacy ZIP mismatch");
        }
    }

    private static void testSelectionsAndPaths(Path temp) throws Exception {
        PackMeta meta = CommonAssetsManager.GSON.fromJson(META, PackMeta.class);
        equal(List.of("early", "late"), GunPackOverlayResolver.resolve(meta, "1.21.11"), "selected order");
        for (String bad : List.of("../escape", "assets", "data", "early")) {
            PackMeta invalid = CommonAssetsManager.GSON.fromJson(META.replace("wrong", bad), PackMeta.class);
            throwsIllegal(() -> GunPackOverlayResolver.resolve(invalid, "1.21.11"), "invalid directory " + bad);
        }
        throwsIllegal(() -> GunPackOverlayResolver.resolve(
                CommonAssetsManager.GSON.fromJson("{\"overlays\":{}}", PackMeta.class), "1.21.11"), "missing entries");
        equal("tags/items/a.json", LegacyGunPackPaths.legacy("tags/item/a.json"), "legacy item alias");
        equal("tags/item/a.json", LegacyGunPackPaths.modern("tags/items/a.json"), "modern item alias");
        yes(LegacyGunPackPaths.legacyDirectories("tags").contains("tags/items"), "listing parent contains alias");
        no(LegacyGunPackPaths.legacyDirectories("tags/item_other").contains("tags/items"), "no prefix collision");
        Path missing = temp.resolve("missing-overlay");
        Files.createDirectories(missing);
        throwsIo(() -> GunPackOverlayResolver.open(missing, "fixture", List.of("late")), "missing overlay");
        Path linked = temp.resolve("linked-overlay");
        Files.createDirectories(linked.resolve("late"));
        Path target = linked.resolve("target.txt");
        Files.writeString(target, "target");
        boolean linksSupported;
        try {
            Files.createSymbolicLink(linked.resolve("late/link.txt"), target);
            linksSupported = true;
        } catch (IOException | UnsupportedOperationException | SecurityException e) {
            linksSupported = false;
        }
        if (linksSupported) throwsIo(() -> GunPackOverlayResolver.open(linked, "fixture", List.of("late")), "overlay symbolic link");
        Path unsafe = temp.resolve("unsafe.zip");
        writeArchive(unsafe, Map.of("late/../escape.txt", "invalid"));
        throwsIo(() -> GunPackOverlayResolver.open(unsafe, "fixture", List.of("late")), "ZIP traversal");
        throwsIo(() -> GunPackOverlayResolver.validateEntryPath("late/data/../x"), "dot dot");
        throwsIo(() -> GunPackOverlayResolver.validateEntryPath("late/data\\x"), "backslash");
    }

    private static void testLayers(Path temp, boolean archive, boolean reverse) throws Exception {
        String suffix = (archive ? "zip" : "dir") + (reverse ? "-reverse" : "");
        Path a = temp.resolve("pack-a-" + suffix + (archive ? ".zip" : ""));
        Path b = temp.resolve("pack-b-" + suffix);
        Map<String, String> files = new LinkedHashMap<>();
        files.put("gunpack.meta.json", META);
        files.put("assets/fixture/check/winner.txt", "base");
        files.put("early/assets/fixture/check/winner.txt", "first");
        files.put("late/assets/fixture/check/winner.txt", "last");
        files.put("wrong/assets/fixture/check/winner.txt", "wrong-version");
        files.put("late/assets/fixture/lang/en_us.json", "{\"first\":\"one\"\n\"second\":\"two\",\"bad\":{\"nested\":\"lost\"}}");
        files.put("data/fixture/check/base.txt", "base-only");
        files.put("data/fixture/recipe/overlay_old.json", "{\"type\":\"minecraft:crafting_shaped\",\"result\":{\"id\":\"minecraft:stick\"}}");
        files.put("late/data/fixture/recipes/overlay_old.json", VANILLA);
        files.put("early/data/fixture/recipes/normal.json", VANILLA);
        files.put("data/fixture/recipes/table.json", "{\"type\":\"tacz:gun_smith_table_crafting\",\"result\":{\"item\":\"tacz:gun\"}}");
        files.put("data/fixture/recipe/current_legacy.json", VANILLA);
        files.put("data/fixture/recipe/broken.json", "not-json");
        files.put("data/fixture/tags/item/targets.json", "base-modern");
        files.put("late/data/fixture/tags/items/targets.json", "overlay-legacy");
        files.put(FILTER, "{\"whitelist\":[\"obsolete:base\"]}");
        files.put("late/" + FILTER, "{\"whitelist\":[\"^fixture:.*$\"],\"blacklist\":[\"fixture:secret\"]}");
        files.put(TAG, "[\"fixture:base\",\"fixture:shared\"]");
        files.put("late/" + TAG, "[\"fixture:overlay\",\"fixture:shared\"]");
        if (archive) writeArchive(a, files); else writeDirectory(a, files);
        writeDirectory(b, Map.of("gunpack.meta.json", "{\"namespace\":\"fixture\"}",
                "assets/fixture/check/winner.txt", "other-pack", FILTER,
                "{\"whitelist\":[\"addon:entry\"],\"blacklist\":[\"^fixture:private/.*$\"]}",
                TAG, "[// comment\n\"fixture:addon\",\"fixture:shared\"]"));
        PackMeta meta = GunPackLoader.readMeta(a);
        var overlayNames = GunPackOverlayResolver.resolve(meta, "1.21.11");
        var aPack = new GunPackLoader.GunPack(a, "fixture", overlayNames);
        var bPack = new GunPackLoader.GunPack(b, "fixture");
        var supplier = GunPackLoader.supplier(null, reverse ? List.of(bPack, aPack) : List.of(aPack, bPack));
        try (PackResources probe = supplier.openPrimary(INFO)) { /* metadata probe must not close later data */ }
        try (PackResources resources = supplier.openFull(INFO, null)) {
            try (PackResources otherOpen = supplier.openFull(INFO, null)) {
                equal(reverse ? "other-pack" : "last", read(otherOpen, PackType.CLIENT_RESOURCES, "check/winner.txt"), "second open");
            }
            check(resources, PackType.CLIENT_RESOURCES, "check", "check/winner.txt", reverse ? "other-pack" : "last");
            check(resources, PackType.SERVER_DATA, "check", "check/base.txt", "base-only");
            check(resources, PackType.SERVER_DATA, "tags", "tags/item/targets.json", "overlay-legacy");
            check(resources, PackType.SERVER_DATA, "tags/item", "tags/item/targets.json", "overlay-legacy");
            check(resources, PackType.SERVER_DATA, "", "tags/item/targets.json", "overlay-legacy");
            var migrated = read(resources, PackType.SERVER_DATA, "recipe/overlay_old.json");
            check(resources, PackType.SERVER_DATA, "recipe", "recipe/overlay_old.json", migrated);
            check(resources, PackType.SERVER_DATA, "", "recipe/overlay_old.json", migrated);
            checkRecipe(migrated);
            checkRecipe(read(resources, PackType.SERVER_DATA, "recipe/current_legacy.json"));
            checkRecipe(read(resources, PackType.SERVER_DATA, "recipe/normal.json"));
            equal("not-json", read(resources, PackType.SERVER_DATA, "recipe/broken.json"), "broken modern recipe stays visible");
            yes(resources.getResource(PackType.SERVER_DATA, id("recipes/table.json")) != null, "legacy workbench stays plural");
            no(resources.getResource(PackType.SERVER_DATA, id("recipe/table.json")) != null, "workbench not exposed to vanilla loader");

            String filterJson = read(resources, PackType.SERVER_DATA, "recipe_filters/default.json");
            check(resources, PackType.SERVER_DATA, "recipe_filters", "recipe_filters/default.json", filterJson);
            RecipeFilter filter = CommonAssetsManager.GSON.fromJson(filterJson, RecipeFilter.class);
            yes(filter.contains(Identifier.parse("fixture:gun/ak47")), "pack whitelist");
            yes(filter.contains(Identifier.parse("addon:entry")), "addon whitelist");
            no(filter.contains(Identifier.parse("obsolete:base")), "overlay replaces its base filter");
            no(filter.contains(Identifier.parse("other:entry")), "whitelist remains restricted");
            no(filter.contains(Identifier.parse("fixture:secret")), "base blacklist");
            no(filter.contains(Identifier.parse("fixture:private/test")), "addon blacklist");
            String tags = read(resources, PackType.SERVER_DATA, "tacz_tags/attachments/scope.json");
            check(resources, PackType.SERVER_DATA, "tacz_tags", "tacz_tags/attachments/scope.json", tags);
            Set<String> actualTags = new java.util.HashSet<>();
            JsonParser.parseString(tags).getAsJsonArray().forEach(v -> actualTags.add(v.getAsString()));
            equal(Set.of("fixture:base", "fixture:overlay", "fixture:shared", "fixture:addon"), actualTags, "additive tags");
            equal(4, JsonParser.parseString(tags).getAsJsonArray().size(), "tag deduplication");
            String lang = read(resources, PackType.CLIENT_RESOURCES, "lang/en_us.json");
            check(resources, PackType.CLIENT_RESOURCES, "lang", "lang/en_us.json", lang);
            JsonObject translations = JsonParser.parseString(lang).getAsJsonObject();
            equal("one", translations.get("first").getAsString(), "language salvage 1");
            equal("two", translations.get("second").getAsString(), "language salvage 2");
            no(translations.has("nested") || translations.has("bad"), "nested language values dropped");
        }
    }

    private static void checkRecipe(String text) {
        JsonObject recipe = JsonParser.parseString(text).getAsJsonObject();
        equal("minecraft:iron_ingot", recipe.getAsJsonObject("key").get("I").getAsString(), "ingredient migration");
        JsonObject result = recipe.getAsJsonObject("result");
        equal("tacz:workbench_b", result.get("id").getAsString(), "result item migration");
        no(result.has("item") || result.has("nbt"), "old fields removed");
        JsonObject data = result.getAsJsonObject("components").getAsJsonObject("minecraft:custom_data");
        equal("fixture:table", data.get("BlockId").getAsString(), "custom identity retained");
        JsonObject shared = data.getAsJsonObject("shared");
        equal(1, shared.get("old").getAsInt(), "legacy data retained");
        equal("new", shared.get("both").getAsString(), "modern data wins");
        equal(2, shared.get("modern").getAsInt(), "modern data retained");
    }

    private static void testFilterRoundTrip() {
        RecipeFilter unrestricted = CommonAssetsManager.GSON.fromJson("{\"blacklist\":[\"^addon:private/.*$\"]}", RecipeFilter.class);
        RecipeFilter client = CommonAssetsManager.GSON.fromJson(CommonAssetsManager.GSON.toJson(unrestricted), RecipeFilter.class);
        yes(client.contains(Identifier.parse("fixture:gun")), "empty whitelist unrestricted on wire");
        no(client.contains(Identifier.parse("addon:private/gun")), "blacklist on wire");
        RecipeFilter invalid = CommonAssetsManager.GSON.fromJson("{\"whitelist\":[\"Invalid Id\"]}", RecipeFilter.class);
        no(invalid.contains(Identifier.parse("fixture:gun")), "invalid nonempty whitelist rejects");
        RecipeFilter roundTrip = CommonAssetsManager.GSON.fromJson(CommonAssetsManager.GSON.toJson(invalid), RecipeFilter.class);
        no(roundTrip.contains(Identifier.parse("fixture:gun")), "invalid whitelist stays restrictive on wire");
    }

    private static void testLanguageRepair() {
        yes(sanitize("{\"key\":\"value\",\"number\":2}").passThrough(), "valid lang bytes unchanged");
        yes(sanitize("\ufeff{/*comment*/'key':'value'}").passThrough(), "lenient lang unchanged");
        for (String bad : List.of("", "[]", "null", "{} trailing", "{\"key\":null}")) {
            var repaired = sanitize(bad);
            no(repaired.passThrough(), "invalid language repaired: " + bad);
            yes(JsonParser.parseString(repaired.json()).isJsonObject(), "repair is a JSON object");
        }
    }

    private static GunPackLangCompat.Result sanitize(String text) {
        return GunPackLangCompat.sanitize(text.getBytes(StandardCharsets.UTF_8));
    }
    private static Identifier id(String path) { return Identifier.parse("fixture:" + path); }
    private static String read(PackResources pack, PackType type, String path) throws Exception { return read(pack.getResource(type, id(path))); }
    private static String read(IoSupplier<InputStream> input) throws Exception {
        if (input == null) throw new AssertionError("Missing resource");
        try (var in = input.get()) { return new String(in.readAllBytes(), StandardCharsets.UTF_8); }
    }
    private static void check(PackResources pack, PackType type, String dir, String path, String expected) throws Exception {
        Map<Identifier, IoSupplier<InputStream>> listed = new LinkedHashMap<>();
        pack.listResources(type, "fixture", dir, (key, value) -> {
            if (listed.put(key, value) != null) throw new AssertionError("duplicate: " + key);
        });
        equal(expected, read(listed.get(id(path))), "list " + path);
        equal(expected, read(pack, type, path), "get " + path);
    }
    private static void writeDirectory(Path root, Map<String, String> files) throws IOException {
        for (var file : files.entrySet()) {
            Path dest = root.resolve(file.getKey());
            Files.createDirectories(dest.getParent());
            Files.writeString(dest, file.getValue());
        }
    }
    private static void writeArchive(Path archive, Map<String, String> files) throws IOException {
        try (var zip = new ZipOutputStream(Files.newOutputStream(archive))) {
            for (var file : files.entrySet()) {
                zip.putNextEntry(new ZipEntry(file.getKey()));
                zip.write(file.getValue().getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
    }
    private static void yes(boolean value, String message) { if (!value) throw new AssertionError(message); }
    private static void no(boolean value, String message) { yes(!value, message); }
    private static void equal(Object expected, Object actual, String message) {
        if (!java.util.Objects.equals(expected, actual)) throw new AssertionError(message + ": expected " + expected + ", got " + actual);
    }
    private static void throwsIllegal(Throwing operation, String message) throws Exception {
        try { operation.run(); throw new AssertionError("expected IllegalArgumentException: " + message); }
        catch (IllegalArgumentException expected) { }
    }
    private static void throwsIo(Throwing operation, String message) throws Exception {
        try { operation.run(); throw new AssertionError("expected IOException: " + message); }
        catch (IOException expected) { }
    }
    @FunctionalInterface private interface Throwing { void run() throws Exception; }
}
