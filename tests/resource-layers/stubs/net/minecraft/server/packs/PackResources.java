package net.minecraft.server.packs;
import java.io.*;
import java.util.Set;
import java.util.function.BiConsumer;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.resources.IoSupplier;
public interface PackResources extends AutoCloseable {
    IoSupplier<InputStream> getRootResource(String... paths);
    IoSupplier<InputStream> getResource(PackType type, Identifier location);
    void listResources(PackType type, String namespace, String path, ResourceOutput output);
    Set<String> getNamespaces(PackType type);
    <T> T getMetadataSection(MetadataSectionType<T> type) throws IOException;
    PackLocationInfo location();
    default String packId() { return location().id(); }
    void close();
    @FunctionalInterface interface ResourceOutput extends BiConsumer<Identifier, IoSupplier<InputStream>> {}
}
