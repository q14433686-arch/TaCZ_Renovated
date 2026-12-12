package com.tacz.guns.resource.convert;

import com.google.gson.JsonParser;
import net.minecraft.server.MinecraftServer;
import net.neoforged.testframework.junit.EphemeralTestServerProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.*;

/** Actual converter and Gson with synthetic packs; this does not load a world or a Fabric mod. */
@ExtendWith(EphemeralTestServerProvider.class)
class UniversalPackConverterConditionsTest {
    // Fabric API 1.20.1 uses an array and a "condition" discriminator, not Forge's "type".
    private static final String CONDITION = "\"fabric:load_conditions\":[{\"condition\":\"fabric:false\"}]";

    private static Path pack(Path root) throws IOException {
        Path source = root.resolve("source");
        write(source, "gunpack.meta.json", "{\"namespace\":\"example\",\"dependencies\":{\"minecraft\":\"1.20.1\"}}");
        return source;
    }

    private static void write(Path root, String name, String json) throws IOException {
        Path file = root.resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, json);
    }

    private static UniversalPackConverter.Result convert(MinecraftServer server, Path source, Path output) throws IOException {
        return new UniversalPackConverter(server.reloadableRegistries().lookup(), Map.of("minecraft", "26.3"))
                .convert(source, output, true);
    }

    @Test void legacyFabricConditionRecipeIsSkippedAndShadowed(MinecraftServer server, @TempDir Path root) throws Exception {
        Path source = pack(root);
        write(source, "data/example/recipes/gated.json", "{\"type\":\"tacz:gun_smith_table_crafting\","
                + "\"materials\":[],\"result\":{\"type\":\"ammo\",\"id\":\"example:ammo\"}," + CONDITION + "}");
        var result = convert(server, source, root.resolve("out"));
        assertEquals("partial", result.report().status);
        assertEquals(1, result.report().skippedRecipes);
        assertEquals("FABRIC_CONDITION", result.report().skippedFiles.getFirst().code());
        assertNotNull(result.packPath());
        try (var zip = new ZipFile(result.packPath().toFile())) {
            var entry = zip.getEntry("compat_26_3/data/example/recipe/gated.json");
            assertNotNull(entry, "a skipped legacy recipe needs a disabled target-path shadow");
            var body = JsonParser.parseString(new String(zip.getInputStream(entry).readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
            assertEquals("neoforge:never", body.getAsJsonArray("neoforge:conditions").get(0).getAsJsonObject().get("type").getAsString());
        }
    }

    @Test void fabricConditionsInOtherDataPathsBlockTheExport(MinecraftServer server, @TempDir Path root) throws Exception {
        Path source = pack(root);
        write(source, "data/example/recipe/modern.json", "{" + CONDITION + "}");
        write(source, "data/example/data/guns/custom.json", "{\"fabric:load_conditions\":{\"condition\":\"fabric:true\"}}");
        var result = convert(server, source, root.resolve("out"));
        assertEquals("failed", result.report().status);
        assertNull(result.packPath());
        assertEquals(2, result.report().diagnostics.stream().filter(d -> d.code().equals("FABRIC_CONDITION")).count());
        assertFalse(Files.exists(root.resolve("out/source-universal.zip")));
    }

    @Test void legacyForgeConditionsStillTranslateToTheTargetKey(MinecraftServer server, @TempDir Path root) throws Exception {
        Path source = pack(root);
        write(source, "data/example/recipes/forge.json", "{\"type\":\"tacz:gun_smith_table_crafting\","
                + "\"materials\":[],\"result\":{\"type\":\"ammo\",\"id\":\"example:ammo\"},"
                + "\"conditions\":[{\"type\":\"forge:not\",\"value\":{\"type\":\"forge:tag_empty\",\"tag\":\"example:parts\"}}]}");
        var result = convert(server, source, root.resolve("out"));
        assertEquals("complete", result.report().status);
        assertNotNull(result.packPath());
        try (var zip = new ZipFile(result.packPath().toFile())) {
            var entry = zip.getEntry("compat_26_3/data/example/recipe/forge.json");
            assertNotNull(entry);
            var body = JsonParser.parseString(new String(zip.getInputStream(entry).readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
            assertFalse(body.has("conditions"));
            var condition = body.getAsJsonArray("neoforge:conditions").get(0).getAsJsonObject();
            assertEquals("neoforge:not", condition.get("type").getAsString());
            assertEquals("neoforge:tag_empty", condition.getAsJsonObject("value").get("type").getAsString());
        }
    }

    @Test void fakeForgeStyleFabricTypeIsNotTreatedAsRealFabricCodec(MinecraftServer server, @TempDir Path root) throws Exception {
        Path source = pack(root);
        write(source, "data/example/recipes/fake.json", "{\"type\":\"tacz:gun_smith_table_crafting\","
                + "\"materials\":[],\"result\":{\"type\":\"ammo\",\"id\":\"example:ammo\"},"
                + "\"conditions\":[{\"type\":\"fabric:false\"}]}");
        var result = convert(server, source, root.resolve("out"));
        assertEquals("partial", result.report().status);
        assertEquals("CONDITION_ADAPTER", result.report().skippedFiles.getFirst().code());
        assertNotNull(result.packPath());
    }

    @Test void malformedOpaqueDataIsPreservedWithAnUncheckedConditionWarning(MinecraftServer server, @TempDir Path root) throws Exception {
        Path source = pack(root);
        String original = "{\"unterminated\":";
        write(source, "data/example/data/guns/broken.json", original);
        var result = convert(server, source, root.resolve("out"));
        assertEquals("complete", result.report().status);
        assertTrue(result.report().diagnostics.stream().anyMatch(d -> d.code().equals("CONDITION_SCAN_SKIPPED")));
        assertNotNull(result.packPath());
        try (var zip = new ZipFile(result.packPath().toFile())) {
            assertEquals(original, new String(zip.getInputStream(zip.getEntry("data/example/data/guns/broken.json")).readAllBytes(), StandardCharsets.UTF_8));
        }
    }

    @Test void oversizedOpaqueDataIsPreservedWithAnUncheckedConditionWarning(MinecraftServer server, @TempDir Path root) throws Exception {
        Path source = pack(root);
        write(source, "data/example/custom/large.json", " ".repeat(16 * 1024 * 1024 + 1));
        var result = convert(server, source, root.resolve("out"));
        assertEquals("complete", result.report().status);
        assertTrue(result.report().diagnostics.stream().anyMatch(d -> d.code().equals("CONDITION_SCAN_SKIPPED")));
        assertNotNull(result.packPath());
        try (var zip = new ZipFile(result.packPath().toFile())) {
            assertEquals(16 * 1024 * 1024 + 1, zip.getEntry("data/example/custom/large.json").getSize());
        }
    }

    @Test void malformedKnownModernDataStillBlocksExport(MinecraftServer server, @TempDir Path root) throws Exception {
        Path source = pack(root);
        write(source, "data/example/recipe/broken.json", "{\"unterminated\":");
        var result = convert(server, source, root.resolve("out"));
        assertEquals("failed", result.report().status);
        assertNull(result.packPath());
        assertTrue(result.report().diagnostics.stream().anyMatch(d -> d.code().equals("INVALID_DATA")));
    }

    @Test void aNestedCustomDataKeyIsNotTreatedAsALoaderCondition(MinecraftServer server, @TempDir Path root) throws Exception {
        Path source = pack(root);
        write(source, "data/example/data/guns/custom.json", "{\"nested\":{" + CONDITION + "}}");
        var result = convert(server, source, root.resolve("out"));
        assertEquals("complete", result.report().status);
        assertNotNull(result.packPath());
        try (var zip = new ZipFile(result.packPath().toFile())) {
            assertNotNull(zip.getEntry("data/example/data/guns/custom.json"));
        }
    }
}
