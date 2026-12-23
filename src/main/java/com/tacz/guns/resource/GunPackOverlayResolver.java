package com.tacz.guns.resource;

import org.apache.maven.artifact.versioning.ArtifactVersion;
import org.apache.maven.artifact.versioning.InvalidVersionSpecificationException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/**
 * TaCZ overlays are selected by Minecraft *version*, not vanilla pack format numbers.
 *
 * <p>Ported from the sister line (1.2.0 content baseline, {@code 05232859}): {@link #resolve}
 * selects overlay directories whose {@code minecraft} predicate matches the running MC version,
 * validating directory names ({@code [a-z0-9_-]+}, not {@code assets}/{@code data}, no
 * duplicates) and rejecting malformed specs. {@link #validateEntryPath} guards ZIP entry names
 * against traversal. Matching runs on Maven {@link GunPackVersions} (this line's loader surface),
 * not Fabric's {@code VersionPredicate}.</p>
 *
 * <p>Layer <em>opening</em> (the sister's {@code open()}) lands in a later batch with vanilla
 * 1.21.11 {@code PathPackResources} API evidence — see
 * docs/records/PORT_120_TO_12111_20261223.md §3c.</p>
 */
public final class GunPackOverlayResolver {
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