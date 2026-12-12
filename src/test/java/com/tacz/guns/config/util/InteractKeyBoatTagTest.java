package com.tacz.guns.config.util;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.tags.TagLoader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** Real TagLoader and production JSON, with synthetic entity IDs and pack resources. */
class InteractKeyBoatTagTest {
    private static final Identifier WHITELIST = Identifier.parse("tacz:interact_key/whitelist");

    private static void write(Path root, String relative, String content) throws IOException {
        Path file = root.resolve(relative);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }

    private static PathPackResources pack(String name, Path root) {
        var info = new PackLocationInfo(name, Component.literal(name), PackSource.DEFAULT, Optional.empty());
        return new PathPackResources(info, root);
    }

    private static Map<Identifier, List<Identifier>> load(Path temporary, boolean replaceBoatTag, String absentEntity)
            throws Exception {
        Path base = temporary.resolve("base");
        Path overlay = temporary.resolve("overlay");
        String whitelist;
        try (var input = InteractKeyBoatTagTest.class.getResourceAsStream(
                "/data/tacz/tags/entity_type/interact_key/whitelist.json")) {
            assertNotNull(input, "the actual packaged TaCZ whitelist");
            whitelist = new String(input.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        }
        write(base, "data/tacz/tags/entity_type/interact_key/whitelist.json", whitelist);
        write(base, "data/minecraft/tags/entity_type/boat.json",
                "{\"values\":[\"minecraft:oak_boat\",\"minecraft:poplar_boat\"]}");
        write(overlay, "data/minecraft/tags/entity_type/boat.json",
                "{\"replace\":" + replaceBoatTag + ",\"values\":[\"fixture:modded_boat\"]}");
        try (var resources = new MultiPackResourceManager(PackType.SERVER_DATA,
                List.of(pack("tacz-boat-base", base), pack("tacz-boat-overlay", overlay)))) {
            // The element lookup is deliberately a fixture, so no registry is modified.
            // Parsing, dependency ordering, optional entries and pack merging are the real TagLoader.
            TagLoader<Identifier> loader = new TagLoader<>(
                    (id, required) -> id.toString().equals(absentEntity) ? Optional.empty() : Optional.of(id),
                    "tags/entity_type");
            return loader.build(loader.load(resources));
        }
    }

    private static Set<Identifier> members(Map<Identifier, List<Identifier>> tags) {
        assertTrue(tags.containsKey(WHITELIST), "the production whitelist must load");
        return Set.copyOf(tags.get(WHITELIST));
    }

    private static Identifier id(String value) {
        return Identifier.parse(value);
    }

    @Test
    void nestedVanillaBoatTagIncludesNewAndModdedMembers(@TempDir Path temporary) throws Exception {
        Set<Identifier> values = members(load(temporary, false, ""));
        assertTrue(values.contains(id("minecraft:oak_boat")));
        assertTrue(values.contains(id("minecraft:poplar_boat")));
        assertTrue(values.contains(id("fixture:modded_boat")));
        assertTrue(values.contains(id("minecraft:oak_chest_boat")));
        assertTrue(values.contains(id("minecraft:poplar_chest_boat")));
        assertTrue(values.contains(id("minecraft:villager")));
        assertFalse(values.contains(id("fixture:unrelated")));
    }

    @Test
    void replacingBoatTagDoesNotLeaveStaleVanillaBoatEntries(@TempDir Path temporary) throws Exception {
        Set<Identifier> values = members(load(temporary, true, ""));
        assertTrue(values.contains(id("fixture:modded_boat")));
        assertFalse(values.contains(id("minecraft:oak_boat")));
        assertFalse(values.contains(id("minecraft:poplar_boat")));
        assertTrue(values.contains(id("minecraft:oak_chest_boat")));
    }

    @Test
    void optionalMissingChestBoatDoesNotDiscardWhitelist(@TempDir Path temporary) throws Exception {
        Set<Identifier> values = members(load(temporary, false, "minecraft:spruce_chest_boat"));
        assertFalse(values.contains(id("minecraft:spruce_chest_boat")));
        assertTrue(values.contains(id("minecraft:oak_chest_boat")));
        assertTrue(values.contains(id("minecraft:poplar_boat")));
    }
}
