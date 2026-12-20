package com.tacz.guns.client.render;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.jar.Manifest;

import static org.junit.jupiter.api.Assertions.*;

/** Validates the test-only reader with tiny synthetic classpath entries. */
class ClasspathTargetReaderTest {
    @TempDir Path temporary;

    private Path jar(String name, String entry, byte[] content) throws IOException {
        Path path = temporary.resolve(name);
        try (var output = new JarOutputStream(Files.newOutputStream(path))) {
            output.putNextEntry(new JarEntry(entry));
            output.write(content);
            output.closeEntry();
        }
        return path;
    }

    @Test void searchesDirectoriesAndArchivesInClasspathOrder() throws IOException {
        Path directory = temporary.resolve("classes with spaces");
        Path target = directory.resolve("example/Widget.class");
        Files.createDirectories(target.getParent());
        Files.write(target, new byte[]{1, 2});
        Path archive = jar("target.jar", "example/Widget.class", new byte[]{3, 4});
        assertArrayEquals(new byte[]{1, 2}, ClasspathTargetReader.read("example/Widget",
                directory + File.pathSeparator + archive));
        assertArrayEquals(new byte[]{3, 4}, ClasspathTargetReader.read("example/Widget",
                archive + File.pathSeparator + directory));
    }

    @Test void ignoresUnrelatedEntriesButReportsMissingTargets() throws IOException {
        Path unrelated = jar("unrelated.jar", "example/Other.class", new byte[]{1});
        Path target = jar("target.jar", "example/Widget.class", new byte[]{7});
        assertArrayEquals(new byte[]{7}, ClasspathTargetReader.read("example/Widget",
                unrelated + File.pathSeparator + target));
        var error = assertThrows(IOException.class,
                () -> ClasspathTargetReader.read("example/Missing", unrelated.toString()));
        assertTrue(error.getMessage().contains("example/Missing.class"));
    }

    @Test void missingOrEmptyClasspathDoesNotFallBackToTheServerRuntime() {
        assertThrows(IllegalStateException.class, () -> ClasspathTargetReader.read("example/Widget", null));
        assertThrows(IllegalStateException.class, () -> ClasspathTargetReader.read("example/Widget", "  "));
        assertThrows(IllegalArgumentException.class, () -> ClasspathTargetReader.read("example/Widget",
                temporary + File.pathSeparator));
    }

    @Test void invalidClassNamesCannotEscapeAClasspathDirectory() {
        assertThrows(IllegalArgumentException.class, () -> ClasspathTargetReader.read("../secret", temporary.toString()));
        assertThrows(IllegalArgumentException.class, () -> ClasspathTargetReader.read("/example/Widget", temporary.toString()));
    }

    @Test void honorsMultiReleaseClassesForTheRunningJdk() throws IOException {
        var manifest = new Manifest();
        manifest.getMainAttributes().put(Attributes.Name.MANIFEST_VERSION, "1.0");
        manifest.getMainAttributes().putValue("Multi-Release", "true");
        Path path = temporary.resolve("multi-release.jar");
        try (var output = new JarOutputStream(Files.newOutputStream(path), manifest)) {
            output.putNextEntry(new JarEntry("example/Widget.class"));
            output.write(new byte[]{1});
            output.closeEntry();
            output.putNextEntry(new JarEntry("META-INF/versions/25/example/Widget.class"));
            output.write(new byte[]{25});
            output.closeEntry();
        }
        assertEquals(25, Runtime.version().feature(), "the project targets Java 25");
        assertArrayEquals(new byte[]{25}, ClasspathTargetReader.read("example/Widget", path.toString()));
    }

    @Test void malformedArchiveFailsRatherThanSilentlyCheckingAnotherEntry() throws IOException {
        Path malformed = temporary.resolve("broken.jar");
        Files.write(malformed, new byte[]{1, 2, 3});
        Path valid = jar("valid.jar", "example/Widget.class", new byte[]{4});
        assertThrows(IOException.class, () -> ClasspathTargetReader.read("example/Widget",
                malformed + File.pathSeparator + valid));
    }
}
