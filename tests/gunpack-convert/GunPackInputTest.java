package com.tacz.guns.resource.convert;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Standalone regression for {@link GunPackInput} (pure file/ZIP + this line's traversal guard;
 * no Minecraft/FML — GunPackOverlayResolver uses slf4j only). Same package as the package-private
 * input class so {@code files} is reachable.
 */
public final class GunPackInputTest {
    public static void main(String[] args) throws IOException {
        Path tmp = Files.createTempDirectory("gunpack-input-test");
        try {
            // Directory: regular files are indexed by relative name.
            Path dir = Files.createDirectories(tmp.resolve("packdir"));
            Files.writeString(dir.resolve("gunpack.meta.json"), "{}");
            Files.writeString(dir.resolve("extra.json"), "{}");
            try (GunPackInput input = new GunPackInput(dir)) {
                check(input.files.containsKey("gunpack.meta.json"), "directory: meta indexed");
                check(input.files.containsKey("extra.json"), "directory: extra indexed");
                check(input.files.size() == 2, "directory: exactly two files, got " + input.files.size());
            }

            // ZIP: a normal entry is indexed.
            Path zip = tmp.resolve("pack.zip");
            try (OutputStream out = Files.newOutputStream(zip); ZipOutputStream zos = new ZipOutputStream(out)) {
                zos.putNextEntry(new ZipEntry("data/foo.json"));
                zos.write("{}".getBytes(StandardCharsets.UTF_8));
                zos.closeEntry();
            }
            try (GunPackInput input = new GunPackInput(zip)) {
                check(input.files.containsKey("data/foo.json"), "zip: entry indexed");
            }

            // ZIP: a traversal entry is rejected by the traversal guard.
            Path evil = tmp.resolve("evil.zip");
            try (OutputStream out = Files.newOutputStream(evil); ZipOutputStream zos = new ZipOutputStream(out)) {
                zos.putNextEntry(new ZipEntry("../evil.json"));
                zos.write("{}".getBytes(StandardCharsets.UTF_8));
                zos.closeEntry();
            }
            boolean rejected = false;
            try (GunPackInput ignored = new GunPackInput(evil)) {
                // construction must throw before this point
            } catch (IOException e) {
                rejected = true;
            }
            check(rejected, "zip: traversal entry rejected");

            System.out.println("PASS: GunPackInput (directory/ZIP indexing, traversal-entry rejection)");
        } finally {
            deleteRecursively(tmp);
        }
    }

    private static void deleteRecursively(Path root) {
        try (var paths = Files.walk(root)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                }
            });
        } catch (IOException ignored) {
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            System.err.println("FAIL: " + message);
            System.exit(1);
        }
    }
}