package com.tacz.guns.resource;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Fail-first probe for the invalid-pack-path question (26.3 record
 * GUNPACK_INVALID_PATH_20261203): does MC 26.2 vanilla {@code PathPackResources}
 * skip files whose names cannot form an {@link Identifier}, or throw while listing?
 *
 * <p>Gun packs go through vanilla {@code PathPackResources} (see
 * {@link GunPackOverlayResolver#open}); every filename-to-ID remap in
 * {@code DelegatingPackResources} is valid-to-valid. If this probe is green,
 * vanilla already {@code tryBuild}-skips illegal names and no
 * {@code GunPackPathResources} wrapper is needed on this line. If it goes red
 * in CI, that failure is the evidence to port the 26.3 wrapper.</p>
 */
class GunPackInvalidPathProbeTest {

    @Test
    void vanillaPathPackSkipsIllegalFilenamesWhileListing(@TempDir Path root) throws Exception {
        Path data = Files.createDirectories(root.resolve("data/tacz/recipes"));
        Files.writeString(data.resolve("valid_recipe.json"), "{}");
        Files.writeString(data.resolve("bayonet_m1930 - Copy.json"), "{}");
        Files.writeString(data.resolve("UPPERCASE.json"), "{}");
        try {
            // NTFS cannot create ':' in a filename; CI is Linux, where this sample matters.
            Files.writeString(data.resolve("bad:name.json"), "{}");
        } catch (Exception ignored) {
            // Probe still covers the space/uppercase cases on such filesystems.
        }

        var info = new PackLocationInfo("probe", Component.literal("probe"), PackSource.DEFAULT, Optional.empty());
        PackResources pack = new PathPackResources(info, root);
        List<Identifier> found = new ArrayList<>();
        assertDoesNotThrow(() -> pack.listResources(PackType.SERVER_DATA, "tacz", "recipes",
                (id, supplier) -> found.add(id)));
        assertTrue(found.contains(Identifier.fromNamespaceAndPath("tacz", "recipes/valid_recipe.json")),
                "valid entries still list: " + found);
        assertEquals(1, found.size(), "illegal filenames are skipped, not listed: " + found);
    }

    @Test
    void overlayEntryValidationRejectsIllegalPaths() {
        assertThrows(Exception.class, () -> GunPackOverlayResolver.validateEntryPath("data\\tacz\\x.json"));
        assertThrows(Exception.class, () -> GunPackOverlayResolver.validateEntryPath("data/tacz/bad:name.json"));
        assertThrows(Exception.class, () -> GunPackOverlayResolver.validateEntryPath("data/../tacz/x.json"));
        assertThrows(Exception.class, () -> GunPackOverlayResolver.validateEntryPath("data//x.json"));
        assertDoesNotThrow(() -> GunPackOverlayResolver.validateEntryPath("data/tacz/recipes/valid_recipe.json"));
    }
}
