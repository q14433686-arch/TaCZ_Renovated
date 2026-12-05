package com.tacz.guns.resource;

import com.tacz.guns.GunMod;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 单层枪包资源（一个目录，或 zip 文件系统里的一个根）。
 * <p>
 * 移植自 NeoForge 26.3 b0a2e0a 的路径保护；保留 26.2 AbstractPackResources。
 * 1.2.0 姊妹线用的是 {@code cn.sh1rocu.tacz.util.forge.PathPackResources}（内部直接调 Fabric 侧的
 * {@code RecipeCompat} 做旧路径兼容）。本线把「旧 {@code recipes/} → {@code recipe/}」兼容留在
 * {@link DelegatingPackResources} 里统一处理（见其 {@code listLegacyVanillaRecipes} /
 * {@code getResource} 回退），所以这里只负责「按路径读文件 / 列文件」。
 * <p>
 * 每个实例只拥有自己这一层；{@link GunPackOverlayResolver#open} 负责给「zip 的基础层」挂上
 * 关闭 {@code FileSystem} 的 {@code close()} 覆写，保证一个 mount 只有一个关闭者。
 */
public class GunPackPathResources extends AbstractPackResources {
    private final Path source;

    /**
     * @param title 展示名；传入枪包目录 / 文件名，便于日志中定位是哪个枪包
     */
    public GunPackPathResources(String packId, Component title, Path source) {
        super(new PackLocationInfo(packId, title, PackSource.DEFAULT, Optional.empty()));
        this.source = source;
    }

    public Path getSource() {
        return this.source;
    }

    protected Path resolve(String... paths) {
        Path path = getSource();
        for (String name : paths) {
            path = path.resolve(name);
        }
        return path;
    }

    @Nullable
    @Override
    public IoSupplier<InputStream> getRootResource(String... paths) {
        // PackResources root lookups receive path segments, not arbitrary paths.
        // Identifier permits dots/slashes in its *path*, so direct lookups also
        // need this check rather than relying only on listing validation.
        for (String segment : paths) {
            if (segment.isEmpty() || segment.equals(".") || segment.equals("..")
                    || segment.indexOf('/') >= 0 || segment.indexOf('\\') >= 0 || segment.indexOf(':') >= 0) {
                return null;
            }
        }
        final Path path = resolve(paths);
        if (!Files.isRegularFile(path)) {
            return null;
        }
        return IoSupplier.create(path);
    }

    @Override
    public void listResources(PackType type, String namespace, String path, PackResources.ResourceOutput resourceOutput) {
        if (!acceptNamespace(type, namespace)) {
            return;
        }
        Path namespaceRoot = resolve(type.getDirectory(), namespace);
        if (!Files.isDirectory(namespaceRoot)) {
            return;
        }
        Path directory = namespaceRoot;
        for (String segment : path.split("/")) {
            if (!segment.isEmpty()) {
                if (!segment.matches("[a-z0-9._-]+") || segment.equals(".") || segment.equals("..")) {
                    GunMod.LOGGER.warn("[GunPackResources] Skipping invalid listing directory '{}/{}/{}' in gun pack '{}' (id '{}', layer '{}').",
                            type.getDirectory(), namespace, path, location().title().getString(), packId(), source);
                    return;
                }
                directory = directory.resolve(segment);
            }
        }
        if (!Files.isDirectory(directory)) {
            return;
        }
        try (Stream<Path> children = Files.walk(directory)) {
            children.filter(Files::isRegularFile).forEach(file -> {
                // ZipPath.relativize() converts literal backslashes to slashes; that
                // could turn an invalid ZIP entry into a conflicting valid ID. Extract
                // actual names with getFileName/getParent instead, and join with '/'.
                String relative = resourcePath(namespaceRoot, file);
                Identifier id = resourceId(namespace, relative);
                if (id == null) {
                    GunMod.LOGGER.warn("[GunPackResources] Skipping invalid resource path '{}/{}/{}' in gun pack '{}' (id '{}', layer '{}').",
                            type.getDirectory(), namespace, relative, location().title().getString(), packId(), source);
                    return;
                }
                resourceOutput.accept(id, IoSupplier.create(file));
            });
        } catch (IOException e) {
            GunMod.LOGGER.warn("Failed to list gun pack resources under {}", directory, e);
        }
    }

    private boolean acceptNamespace(PackType type, String namespace) {
        // Empty and '.' cannot name a child directory, even though Identifier's
        // character-only validation accepts them. '..' is rejected by that API.
        if (!namespace.isEmpty() && !namespace.equals(".") && !namespace.equals("..") && resourceId(namespace, "namespace_probe") != null) {
            return true;
        }
        GunMod.LOGGER.warn("[GunPackResources] Skipping invalid namespace '{}/{}' in gun pack '{}' (id '{}', layer '{}').",
                type.getDirectory(), namespace, location().title().getString(), packId(), source);
        return false;
    }

    // tryParse is already used by this 26.2 line. No consumer/supplier exceptions
    // are caught: only malformed resource IDs are skipped.
    @Nullable
    private static Identifier resourceId(String namespace, String path) {
        return Identifier.tryParse(namespace + ":" + path);
    }

    private static String resourcePath(Path namespaceRoot, Path file) {
        var segments = new ArrayDeque<String>();
        for (Path part = file; !namespaceRoot.equals(part); part = part.getParent()) {
            if (part == null || part.getFileName() == null) {
                throw new IllegalStateException("Resource is not under namespace root: " + file);
            }
            segments.addFirst(part.getFileName().toString());
        }
        return String.join("/", segments);
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        return getNamespacesFromDisk(type);
    }

    private Set<String> getNamespacesFromDisk(PackType type) {
        try {
            Path root = resolve(type.getDirectory());
            try (Stream<Path> walker = Files.walk(root, 1)) {
                return walker
                        .filter(path -> !path.equals(root) && Files.isDirectory(path))
                        // As above, getFileName preserves a ZIP entry's literal '\\'.
                        .map(path -> path.getFileName().toString())
                        .filter(namespace -> acceptNamespace(type, namespace))
                        .collect(Collectors.toSet());
            }
        } catch (IOException e) {
            if (type == PackType.SERVER_DATA) {
                return this.getNamespaces(PackType.CLIENT_RESOURCES);
            } else {
                return Collections.emptySet();
            }
        }
    }

    @Override
    public IoSupplier<InputStream> getResource(PackType type, Identifier location) {
        // 语言文件始终按 CLIENT_RESOURCES 读取（姊妹线同款：枪包里 lang/ 不按 data 目录摆放时也能命中）
        return this.getRootResource(getPathFromLocation(location.getPath().startsWith("lang/") ? PackType.CLIENT_RESOURCES : type, location));
    }

    private static String[] getPathFromLocation(PackType type, Identifier location) {
        String[] parts = location.getPath().split("/");
        String[] result = new String[parts.length + 2];
        result[0] = type.getDirectory();
        result[1] = location.getNamespace();
        System.arraycopy(parts, 0, result, 2, parts.length);
        return result;
    }

    @Override
    public void close() {
    }

    @Override
    public String toString() {
        return String.format(Locale.ROOT, "%s: %s (%s)", getClass().getName(), this.packId(), getSource());
    }
}
