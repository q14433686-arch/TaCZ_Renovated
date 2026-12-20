package com.tacz.guns.resource;

import com.tacz.guns.GunMod;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackSource;

import java.io.IOException;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.zip.ZipFile;

/** Select TaCZ overlays by Minecraft version and open each archive with its own lifetime. */
public final class GunPackOverlayResolver {
    private GunPackOverlayResolver() {}

    public static List<String> resolve(PackMeta meta, String minecraftVersion) {
        if (meta.getOverlays() == null) return List.of();
        var entries = meta.getOverlays().entries();
        if (entries == null) throw new IllegalArgumentException("overlays.entries must be an array");
        var seen = new HashSet<String>();
        var selected = new ArrayList<String>();
        for (var entry : entries) {
            String dir = entry == null ? null : entry.directory();
            // Validate even entries that do not apply to this game version.
            if (dir == null || !dir.matches("[a-z0-9_-]+") || dir.equals("assets") || dir.equals("data") || !seen.add(dir)) {
                throw new IllegalArgumentException("Invalid or duplicate overlay directory: " + dir);
            }
            if (GunPackVersionPredicate.matches(entry.minecraft(), minecraftVersion)) selected.add(dir);
        }
        return List.copyOf(selected);
    }

    /** Highest-priority layer first, base last. A new ZIP filesystem belongs to this open. */
    static List<PackResources> open(Path path, String name, List<String> selected) throws IOException {
        boolean directory = Files.isDirectory(path);
        if (!directory && !selected.isEmpty()) {
            // ZIP filesystems can normalize away traversal. Inspect original entry names first.
            try (ZipFile zip = new ZipFile(path.toFile())) {
                var entries = zip.entries();
                while (entries.hasMoreElements()) {
                    String entry = entries.nextElement().getName();
                    int slash = entry.indexOf('/');
                    if (slash >= 0 && selected.contains(entry.substring(0, slash))) validateEntryPath(entry);
                }
            }
        }
        FileSystem archive = directory ? null : FileSystems.newFileSystem(path, Map.of());
        try {
            Path root = directory ? path.toRealPath() : archive.getPath("/");
            var info = new PackLocationInfo(name, Component.literal(name), PackSource.DEFAULT, Optional.empty());
            var layers = new ArrayList<PackResources>(selected.size() + 1);
            for (String dir : selected.reversed()) {
                Path overlay = root.resolve(dir);
                if (!Files.isDirectory(overlay)) throw new IOException("Missing overlay: " + dir);
                if (directory) {
                    try (var children = Files.walk(overlay)) {
                        for (var it = children.iterator(); it.hasNext();) {
                            Path child = it.next();
                            // Vanilla's path pack may resolve a linked file in getResource but
                            // omit it while listing. Refuse links in overlays so both paths agree
                            // and an overlay cannot escape the validated root.
                            if (Files.isSymbolicLink(child)) {
                                throw new IOException("Symbolic links are not allowed inside an overlay: " + child);
                            }
                        }
                    }
                }
                layers.add(new PathPackResources(info, overlay));
            }
            layers.add(new PathPackResources(info, root) {
                @Override public void close() {
                    if (archive != null) {
                        try { archive.close(); }
                        catch (IOException e) { GunMod.LOGGER.warn("Closing gun pack {}", path, e); }
                    }
                }
            });
            return layers;
        } catch (IOException | RuntimeException | Error failure) {
            if (archive != null) {
                try { archive.close(); } catch (IOException suppressed) { failure.addSuppressed(suppressed); }
            }
            throw failure;
        }
    }

    public static void validateEntryPath(String name) throws IOException {
        String relative = name.endsWith("/") ? name.substring(0, name.length() - 1) : name;
        if (name.contains("\\") || name.contains(":")) throw new IOException("Invalid pack path: " + name);
        for (String segment : relative.split("/", -1)) {
            if (segment.isEmpty() || segment.equals(".") || segment.equals("..")) throw new IOException("Invalid pack path: " + name);
        }
    }
}
