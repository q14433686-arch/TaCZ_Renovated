package com.tacz.guns.resource;

import com.google.gson.Gson;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;

import java.io.IOException;
import java.util.List;

/**
 * Standalone regression for overlay resolution + ZIP entry-path validation. Pure logic —
 * PackMeta is built via Gson (the real parse path), no Minecraft/FML runtime. Mirrors the
 * sister line's GunPackOverlayResolver semantics on Maven predicates.
 */
public final class GunPackOverlayResolverTest {
    private static final Gson GSON = new Gson();

    public static void main(String[] args) throws Exception {
        var mc = new DefaultArtifactVersion("1.21.11");

        // No overlays → empty selection.
        check(GunPackOverlayResolver.resolve(meta("{\"namespace\":\"tacz\"}"), mc).isEmpty(), "no overlays → empty");

        // overlays.entries == null → IllegalArgumentException.
        checkThrowsIae(() -> GunPackOverlayResolver.resolve(meta("{\"namespace\":\"tacz\",\"overlays\":{\"entries\":null}}"), mc), "null entries");

        // Selection: only matching MC predicate dirs, in entry order.
        List<String> selected = GunPackOverlayResolver.resolve(meta(
                "{\"namespace\":\"tacz\",\"overlays\":{\"entries\":["
                        + "{\"directory\":\"overlay_121\",\"minecraft\":\"[1.21.1]\"},"
                        + "{\"directory\":\"overlay_12111\",\"minecraft\":\"[1.21.11]\"},"
                        + "{\"directory\":\"overlay_any\",\"minecraft\":\"[1.21,1.22)\"},"
                        + "{\"directory\":\"overlay_26\",\"minecraft\":\"[1.22,)\"}]}}"), mc);
        check(selected.equals(List.of("overlay_12111", "overlay_any")), "selection order + filtering: " + selected);

        // >= predicate.
        check(GunPackOverlayResolver.resolve(meta(
                "{\"namespace\":\"tacz\",\"overlays\":{\"entries\":[{\"directory\":\"ov_ge\",\"minecraft\":\">=1.21\"}]}}"), mc)
                .equals(List.of("ov_ge")), ">= predicate selects");

        // Invalid directory names.
        checkThrowsIae(() -> resolveEntry("Overlay!", mc), "uppercase/illegal char");
        checkThrowsIae(() -> resolveEntry("assets", mc), "reserved 'assets'");
        checkThrowsIae(() -> resolveEntry("data", mc), "reserved 'data'");
        checkThrowsIae(() -> resolveEntry("ov/erlay", mc), "slash in dir");
        checkThrowsIae(() -> resolveEntry("", mc), "empty dir");
        checkThrowsIae(() -> resolveEntry(null, mc), "null entry dir");

        // Duplicate directory.
        checkThrowsIae(() -> GunPackOverlayResolver.resolve(meta(
                "{\"namespace\":\"tacz\",\"overlays\":{\"entries\":["
                        + "{\"directory\":\"ov\",\"minecraft\":\"[1.21.11]\"},"
                        + "{\"directory\":\"ov\",\"minecraft\":\"[1.21.11]\"}]}}"), mc), "duplicate dir");

        // Malformed MC spec in an entry → IllegalArgumentException from GunPackVersions.
        checkThrowsIae(() -> GunPackOverlayResolver.resolve(meta(
                "{\"namespace\":\"tacz\",\"overlays\":{\"entries\":[{\"directory\":\"ov\",\"minecraft\":\"[1.21.11\"}]}}"), mc), "malformed overlay spec");

        // validateEntryPath: valid forms pass.
        GunPackOverlayResolver.validateEntryPath("data/tacz/recipe/foo.json");
        GunPackOverlayResolver.validateEntryPath("assets/tacz/textures/pack.png");
        GunPackOverlayResolver.validateEntryPath("dir/");
        // Traversal / illegal characters rejected.
        checkThrowsIo(() -> GunPackOverlayResolver.validateEntryPath("data/../evil.json"), "parent traversal");
        checkThrowsIo(() -> GunPackOverlayResolver.validateEntryPath("data/./x.json"), "dot segment");
        checkThrowsIo(() -> GunPackOverlayResolver.validateEntryPath("a\\b.json"), "backslash");
        checkThrowsIo(() -> GunPackOverlayResolver.validateEntryPath("a:b.json"), "colon");
        checkThrowsIo(() -> GunPackOverlayResolver.validateEntryPath(""), "empty name");
        checkThrowsIo(() -> GunPackOverlayResolver.validateEntryPath("dir//x.json"), "empty segment");

        System.out.println("PASS: overlay resolution (select/filter/validate) + entry-path traversal guards");
    }

    private static PackMeta meta(String json) {
        return GSON.fromJson(json, PackMeta.class);
    }

    private static void resolveEntry(String dir, DefaultArtifactVersion mc) throws Exception {
        GunPackOverlayResolver.resolve(meta(
                "{\"namespace\":\"tacz\",\"overlays\":{\"entries\":[{\"directory\":"
                        + (dir == null ? "null" : "\"" + dir + "\"") + ",\"minecraft\":\"[1.21.11]\"}]}}"), mc);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            System.err.println("FAIL: " + message);
            System.exit(1);
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    private static void checkThrowsIae(ThrowingRunnable r, String message) {
        try {
            r.run();
        } catch (IllegalArgumentException e) {
            return;
        } catch (Exception e) {
            System.err.println("FAIL: " + message + " threw wrong type: " + e);
            System.exit(1);
        }
        System.err.println("FAIL: " + message + " did not throw");
        System.exit(1);
    }

    private static void checkThrowsIo(ThrowingRunnable r, String message) {
        try {
            r.run();
        } catch (IOException e) {
            return;
        } catch (Exception e) {
            System.err.println("FAIL: " + message + " threw wrong type: " + e);
            System.exit(1);
        }
        System.err.println("FAIL: " + message + " did not throw");
        System.exit(1);
    }
}