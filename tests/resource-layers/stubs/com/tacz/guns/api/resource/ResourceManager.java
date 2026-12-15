package com.tacz.guns.api.resource;
import java.util.List;
public final class ResourceManager {
    public static final List<ExtraEntry> EXTRA_ENTRIES = List.of();
    public record ExtraEntry(Class<?> modMainClass, String srcPath, String extraDirName) {}
}
