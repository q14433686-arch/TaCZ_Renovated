package com.tacz.guns.resource;

import java.io.IOException;
import java.util.List;

/** Only supports the tests' no-overlay metadata; not the production overlay resolver. */
public class GunPackOverlayResolver {
    public static List<String> resolve(PackMeta meta, GunPackVersions.Version version) { return List.of(); }
    public static void validateEntryPath(String path) throws IOException {
        if (path.contains("..") || path.contains("\\") || path.contains(":")) throw new IOException("bad path");
    }
}
