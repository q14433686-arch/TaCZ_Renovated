package com.tacz.guns.resource.manager;

import com.google.gson.JsonParser;
import com.tacz.guns.resource.CommonAssetsManager;
import com.tacz.guns.resource.network.DataType;
import net.minecraft.SharedConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.testframework.junit.EphemeralTestServerProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** Real datapack reloads on NeoForge's headless JUnit server, without a world or players. */
@ExtendWith(EphemeralTestServerProvider.class)
class TableRecipeReloadIntegrationTest {
    private static final String NAMESPACE = "tacz_condition_test";
    private static final String BODY = "{\"type\":\"tacz:gun_smith_table_crafting\",\"materials\":[],"
            + "\"result\":{\"type\":\"ammo\",\"id\":\"tacz_condition_test:ammo\"}}";
    private static final String ALWAYS = "{\"type\":\"neoforge:always\"}";
    private static final String NEVER = "{\"type\":\"neoforge:never\"}";
    private static final String TAG_EMPTY = "{\"type\":\"neoforge:tag_empty\",\"tag\":\"tacz_condition_test:probe\"}";
    private static final String TAG_NONEMPTY = "{\"type\":\"neoforge:not\",\"value\":" + TAG_EMPTY + "}";

    private static String inline(String condition) {
        return BODY.substring(0, BODY.length() - 1) + ",\"neoforge:conditions\":[" + condition + "]}";
    }

    private static String wrapped(String condition) {
        return "{\"neoforge:conditions\":[" + condition + "],\"neoforge:value\":" + BODY + "}";
    }

    private static void write(Path root, String relative, String contents) throws IOException {
        Path file = root.resolve(relative);
        Files.createDirectories(file.getParent());
        Files.writeString(file, contents);
    }

    private static void recipe(Path root, String directory, String name, String json) throws IOException {
        write(root, "data/" + NAMESPACE + "/" + directory + "/" + name + ".json", json);
    }

    private static void setProbeTag(Path root, boolean populated) throws IOException {
        write(root, "data/" + NAMESPACE + "/tags/item/probe.json",
                populated ? "{\"replace\":true,\"values\":[\"minecraft:stone\"]}" : "{\"replace\":true,\"values\":[]}");
    }

    private static void assertCached(CommonAssetsManager manager, String name, boolean present) {
        Identifier id = Identifier.fromNamespaceAndPath(NAMESPACE, name);
        assertEquals(present, manager.getTableRecipe(id) != null, name + " server cache");
        var cache = manager.getNetworkCache().get(DataType.RECIPES);
        assertNotNull(cache, "recipe network cache");
        assertEquals(present, cache.containsKey(id), name + " network cache");
        if (present && name.endsWith("wrapped")) {
            var body = JsonParser.parseString(cache.get(id)).getAsJsonObject();
            assertEquals("tacz:gun_smith_table_crafting", body.get("type").getAsString());
            assertFalse(body.has("neoforge:value"));
        }
    }

    @Test
    void reloadUsesNativeRegistryAndCurrentStagedTagsForBothCaches(MinecraftServer server) throws Exception {
        Path datapacks = server.getWorldPath(LevelResource.DATAPACK_DIR);
        Files.createDirectories(datapacks);
        Path pack = Files.createTempDirectory(datapacks, "tacz-condition-test-");
        var format = SharedConstants.getCurrentVersion().packVersion(PackType.SERVER_DATA);
        String version = "[" + format.major() + "," + format.minor() + "]";
        write(pack, "pack.mcmeta", "{\"pack\":{\"description\":\"TaCZ JUnit conditions\",\"min_format\":"
                + version + ",\"max_format\":" + version + "}}");
        recipe(pack, "recipe", "current_on", inline(ALWAYS));
        recipe(pack, "recipe", "current_off", inline(NEVER));
        recipe(pack, "recipe", "current_wrapped", wrapped(ALWAYS));
        recipe(pack, "recipe", "current_tag_empty", inline(TAG_EMPTY));
        recipe(pack, "recipes", "legacy_on", inline(ALWAYS));
        recipe(pack, "recipes", "legacy_off", inline(NEVER));
        recipe(pack, "recipes", "legacy_wrapped", wrapped(ALWAYS));
        recipe(pack, "recipes", "legacy_tag_empty", inline(TAG_EMPTY));
        recipe(pack, "recipes", "legacy_tag_nonempty", inline(TAG_NONEMPTY));
        recipe(pack, "recipes", "legacy_bad", inline("{\"type\":\"tacz_condition_test:unknown\"}"));
        recipe(pack, "recipes", "shadow", BODY);
        recipe(pack, "recipe", "shadow", inline(NEVER));
        setProbeTag(pack, true);

        var repository = server.getPackRepository();
        List<String> original = CompletableFuture.supplyAsync(() -> repository.getSelectedPacks().stream()
                .map(Pack::getId).toList(), server).get(30, TimeUnit.SECONDS);
        String packId = "file/" + pack.getFileName();
        try {
            CompletableFuture.runAsync(repository::reload, server).get(30, TimeUnit.SECONDS);
            assertTrue(repository.isAvailable(packId), "test datapack was discovered");
            List<String> enabled = new ArrayList<>(original);
            enabled.add(packId);
            server.reloadResources(enabled).get(120, TimeUnit.SECONDS);
            var first = CommonAssetsManager.getInstance();
            assertNotNull(first);
            for (String name : List.of("current_on", "current_wrapped", "legacy_on", "legacy_wrapped", "legacy_tag_nonempty")) {
                assertCached(first, name, true);
            }
            for (String name : List.of("current_off", "current_tag_empty", "legacy_off", "legacy_tag_empty", "legacy_bad", "shadow")) {
                assertCached(first, name, false);
            }

            setProbeTag(pack, false);
            server.reloadResources(enabled).get(120, TimeUnit.SECONDS);
            var second = CommonAssetsManager.getInstance();
            assertNotNull(second);
            assertCached(second, "current_tag_empty", true);
            assertCached(second, "legacy_tag_empty", true);
            assertCached(second, "legacy_tag_nonempty", false);
            assertCached(second, "shadow", false);
        } finally {
            // The ephemeral server is shared with other JUnit classes: restore its
            // original pack selection even if an assertion or reload fails.
            server.reloadResources(original).get(120, TimeUnit.SECONDS);
            try (var paths = Files.walk(pack)) {
                for (Path path : paths.sorted(java.util.Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
            }
            CompletableFuture.runAsync(repository::reload, server).get(30, TimeUnit.SECONDS);
        }
    }
}
