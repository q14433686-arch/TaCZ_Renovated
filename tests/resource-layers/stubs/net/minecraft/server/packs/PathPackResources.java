package net.minecraft.server.packs;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.IoSupplier;
/** Minimal NIO adapter for logic/lifetime tests, not the actual Minecraft class. */
public class PathPackResources extends AbstractPackResources {
    private final Path root;
    public PathPackResources(PackLocationInfo info, Path root) { super(info); this.root = root; }
    public IoSupplier<InputStream> getRootResource(String... paths) { return null; }
    public IoSupplier<InputStream> getResource(PackType type, Identifier id) {
        Path path = root.resolve(type.getDirectory()).resolve(id.getNamespace()).resolve(id.getPath());
        return Files.isRegularFile(path) ? IoSupplier.create(path) : null;
    }
    public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
        Path base = root.resolve(type.getDirectory()).resolve(namespace), dir = base.resolve(path);
        if (!Files.exists(dir)) return;
        try (var files = Files.walk(dir)) {
            files.filter(Files::isRegularFile).forEach(file -> {
                String relative = base.relativize(file).toString().replace('\\', '/');
                output.accept(Identifier.fromNamespaceAndPath(namespace, relative), IoSupplier.create(file));
            });
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }
    public Set<String> getNamespaces(PackType type) {
        Path dir = root.resolve(type.getDirectory());
        if (!Files.isDirectory(dir)) return Set.of();
        try (var paths = Files.list(dir)) {
            return paths.filter(Files::isDirectory).map(p -> p.getFileName().toString()).collect(java.util.stream.Collectors.toSet());
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }
    public void close() {}
}
