package com.tacz.guns.resource.manager;

import com.google.gson.JsonParser;
import com.tacz.guns.resource.CommonAssetsManager;
import com.tacz.guns.resource.network.DataType;
import net.minecraft.SharedConstants;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.tags.TagLoader;
import net.minecraft.util.Util;
import net.neoforged.testframework.junit.EphemeralTestServerProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
        var serverIds = manager.getAllTableRecipes().stream().map(Map.Entry::getKey).toList();
        assertEquals(present, manager.getTableRecipe(id) != null,
                name + " server cache; cached=" + serverIds);
        var cache = manager.getNetworkCache().get(DataType.RECIPES);
        assertNotNull(cache, "recipe network cache");
        assertEquals(present, cache.containsKey(id),
                name + " network cache; keys=" + cache.keySet());
        if (present && name.endsWith("wrapped")) {
            var body = JsonParser.parseString(cache.get(id)).getAsJsonObject();
            assertEquals("tacz:gun_smith_table_crafting", body.get("type").getAsString());
            assertFalse(body.has("neoforge:value"));
        }
    }

    private static void reloadResources(MinecraftServer server, Path pack) throws Exception {
        List<PackResources> packs = new ArrayList<>();
        for (Pack selected : server.getPackRepository().getSelectedPacks()) {
            packs.add(selected.open());
        }
        var info = new PackLocationInfo("tacz-condition-test", Component.literal("TaCZ condition test"),
                PackSource.DEFAULT, Optional.empty());
        packs.add(new PathPackResources(info, pack));
        try (var resources = new MultiPackResourceManager(PackType.SERVER_DATA, packs)) {
            var tags = TagLoader.loadTagsForExistingRegistries(resources, server.registries().compositeAccess());
            ReloadableServerResources.loadResources(resources, server.registries(), tags,
                    server.getWorldData().enabledFeatures(), Commands.CommandSelection.INTEGRATED,
                    server.getFunctionCompilationPermissions(), Util.backgroundExecutor(), server)
                    .get(120, TimeUnit.SECONDS);
        }
    }

    @Test
    void reloadUsesNativeRegistryAndCurrentStagedTagsForBothCaches(MinecraftServer server, @TempDir Path pack) throws Exception {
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

        // The shared ephemeral server has no overworld, so its high-level
        // MinecraftServer.reloadResources() cannot run NeoForge's player sync. Exercise
        // the same registry/listener loading stage directly, then restore the singleton.
        var singleton = CommonAssetsManager.class.getDeclaredField("INSTANCE");
        singleton.setAccessible(true);
        Object original = singleton.get(null);
        try {
            reloadResources(server, pack);
            var first = CommonAssetsManager.getInstance();
            assertNotNull(first);
            assertNotSame(original, first, "the reload event installed a new manager");
            for (String name : List.of("current_on", "current_wrapped", "legacy_on", "legacy_wrapped", "legacy_tag_nonempty")) {
                assertCached(first, name, true);
            }
            for (String name : List.of("current_off", "current_tag_empty", "legacy_off", "legacy_tag_empty", "legacy_bad", "shadow")) {
                assertCached(first, name, false);
            }

            setProbeTag(pack, false);
            reloadResources(server, pack);
            var second = CommonAssetsManager.getInstance();
            assertNotNull(second);
            assertNotSame(first, second, "each reload must use a fresh manager and condition context");
            assertCached(second, "current_on", true);
            assertCached(second, "legacy_on", true);
            assertCached(second, "current_off", false);
            assertCached(second, "legacy_off", false);
            assertCached(second, "current_tag_empty", true);
            assertCached(second, "legacy_tag_empty", true);
            assertCached(second, "legacy_tag_nonempty", false);
            assertCached(second, "shadow", false);
        } finally {
            singleton.set(null, original);
        }
    }
}
