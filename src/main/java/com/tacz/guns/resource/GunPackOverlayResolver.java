package com.tacz.guns.resource;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.PackSource;
import org.apache.maven.artifact.versioning.ArtifactVersion;
import org.apache.maven.artifact.versioning.InvalidVersionSpecificationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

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

/**
 * TaCZ overlays are selected by Minecraft *version*, not vanilla pack format numbers.
 *
 * <p>Ported from the sister line (1.2.0 content baseline, {@code 05232859}): {@link #resolve}
 * selects overlay directories whose {@code minecraft} predicate matches the running MC version;
 * {@link #open} mounts them as pack-resource layers (highest-priority first, base last);
 * {@link #validateEntryPath} guards ZIP entry names against traversal. Matching runs on Maven
 * {@link GunPackVersions} (this line's loader surface), and layers use vanilla 1.21.11
 * {@code PathPackResources(PackLocationInfo, Path)} — NOT the sister's custom
 * {@code (String, boolean, Path)} class. API evidence:
 * docs/records/api-evidence-1.21.11-pack-20261223.txt.</p>
 */
public final class GunPackOverlayResolver {
    private static final Logger LOGGER = LoggerFactory.getLogger(GunPackOverlayResolver.class);

    private GunPackOverlayResolver() {}

    /** Selected overlay directory names, in entry order. Empty when the pack declares none. */
    public static List<String> resolve(PackMeta meta, ArtifactVersion minecraft) throws InvalidVersionSpecificationException {
        if (meta.getOverlays() == null) {
            return List.of();
        }
        var entries = meta.getOverlays().entries();
        if (entries == null) {
            throw new IllegalArgumentException("overlays.entries must be an array");
        }
        var seen = new HashSet<String>();
        var selected = new ArrayList<String>();
        for (var entry : entries) {
            String dir = entry == null ? null : entry.directory();
            if (dir == null || !dir.matches("[a-z0-9_-]+") || dir.equals("assets") || dir.equals("data") || !seen.add(dir)) {
                throw new IllegalArgumentException("Invalid or duplicate overlay directory: " + dir);
            }
            if (GunPackVersions.matches(entry.minecraft(), minecraft)) {
                selected.add(dir);
            }
        }
        return List.copyOf(selected);
    }

    /**
     * Open the pack as resource layers, highest-priority first and the base last
     * (sister ordering: {@code selected} reversed, then base). Directory packs are walked
     * for symlink escapes; ZIP packs are mounted as a filesystem and the base layer owns
     * the archive close. Only used for packs that actually selected overlays.
     */
    static List<PackResources> open(Path path, String name, List<String> selected) throws IOException {
        boolean directory = Files.isDirectory(path);
        if (!directory && !selected.isEmpty()) {
            // Validate the original entry names, before the ZIP filesystem normalizes paths.
            try (ZipFile zip = new ZipFile(path.toFile())) {
                var entries = zip.entries();
                while (entries.hasMoreElements()) {
                    String entry = entries.nextElement().getName();
                    int slash = entry.indexOf('/');
                    if (slash >= 0 && selected.contains(entry.substring(0, slash))) {
                        validateEntryPath(entry);
                    }
                }
            }
        }
        FileSystem archive = directory ? null : FileSystems.newFileSystem(path, Map.of());
        try {
            Path root = directory ? path.toRealPath() : archive.getPath("/");
            var layers = new ArrayList<PackResources>(selected.size() + 1);
            PackLocationInfo location = new PackLocationInfo(name, Component.literal(name), PackSource.DEFAULT, Optional.empty());
            for (String dir : selected.reversed()) {
                Path overlay = root.resolve(dir);
                if (!Files.isDirectory(overlay)) {
                    throw new IOException("Missing overlay: " + dir);
                }
                if (directory) {
                    try (var children = Files.walk(overlay)) {
                        for (var it = children.iterator(); it.hasNext(); ) {
                            Path child = it.next();
                            if (Files.isSymbolicLink(child) && (Files.isDirectory(child) || !child.toRealPath().startsWith(root))) {
                                throw new IOException("Linked overlay path outside layer: " + child);
                            }
                        }
                    }
                }
                layers.add(new PathPackResources(location, overlay));
            }
            // Exactly one close owner per mount: the base layer closes the ZIP archive.
            // Opening metadata, another repository or a reload must never borrow this mount.
            layers.add(new PathPackResources(location, root) {
                @Override
                public void close() {
                    if (archive != null) {
                        try {
                            archive.close();
                        } catch (IOException e) {
                            LOGGER.warn("Closing gun pack {}", path, e);
                        }
                    }
                }
            });
            return layers;
        } catch (IOException | RuntimeException | Error e) {
            if (archive != null) {
                try {
                    archive.close();
                } catch (IOException suppressed) {
                    e.addSuppressed(suppressed);
                }
            }
            throw e;
        }
    }

    /** Reject ZIP entry names that could escape the pack root (backslash, colon, empty/./.. segments). */
    public static void validateEntryPath(String name) throws IOException {
        String relative = name.endsWith("/") ? name.substring(0, name.length() - 1) : name;
        if (name.contains("\\") || name.contains(":")) {
            throw new IOException("Invalid pack path: " + name);
        }
        for (String segment : relative.split("/", -1)) {
            if (segment.isEmpty() || segment.equals(".") || segment.equals("..")) {
                throw new IOException("Invalid pack path: " + name);
            }
        }
    }
}
