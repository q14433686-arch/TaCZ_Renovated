package com.tacz.guns.client.render;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarFile;
import java.util.regex.Pattern;

/** Reads compile-time targets without loading client classes on the JUnit server. */
final class ClasspathTargetReader {
    static final String CLASSPATH_PROPERTY = "tacz.clientTargetClasspath";

    private ClasspathTargetReader() {}

    static byte[] read(String internalName) throws IOException {
        return read(internalName, System.getProperty(CLASSPATH_PROPERTY));
    }

    static byte[] read(String internalName, String classpath) throws IOException {
        if (classpath == null || classpath.isBlank()) {
            throw new IllegalStateException("Missing resolved compile classpath: " + CLASSPATH_PROPERTY);
        }
        if (!internalName.matches("[A-Za-z0-9_$]+(?:/[A-Za-z0-9_$]+)*")) {
            throw new IllegalArgumentException("Invalid internal class name: " + internalName);
        }
        String entryName = internalName + ".class";
        for (String element : classpath.split(Pattern.quote(File.pathSeparator), -1)) {
            if (element.isEmpty()) {
                throw new IllegalArgumentException("Empty compile classpath element");
            }
            Path path = Path.of(element);
            if (Files.isDirectory(path)) {
                Path candidate = path.resolve(entryName);
                if (Files.isRegularFile(candidate)) {
                    return Files.readAllBytes(candidate);
                }
            } else if (Files.isRegularFile(path)) {
                // A malformed archive fails the test rather than being silently ignored.
                try (JarFile jar = new JarFile(path.toFile(), false, JarFile.OPEN_READ, Runtime.version())) {
                    var entry = jar.getJarEntry(entryName);
                    if (entry != null) {
                        try (var input = jar.getInputStream(entry)) {
                            return input.readAllBytes();
                        }
                    }
                }
            }
        }
        throw new FileNotFoundException("Missing target class on resolved compile classpath: " + entryName);
    }
}
