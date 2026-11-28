package net.minecraft.server.packs.resources;
import java.io.*;
import java.nio.file.*;
@FunctionalInterface public interface IoSupplier<T> {
    T get() throws IOException;
    static IoSupplier<InputStream> create(Path path) { return () -> Files.newInputStream(path); }
}
