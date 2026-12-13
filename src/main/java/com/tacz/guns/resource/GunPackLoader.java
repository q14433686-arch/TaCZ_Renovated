package com.tacz.guns.resource;

import com.google.gson.JsonParseException;
import com.tacz.guns.GunMod;
import com.tacz.guns.api.resource.ResourceManager;
import com.tacz.guns.config.PreLoadConfig;
import com.tacz.guns.resource.GunPackVersions.Version;
import com.tacz.guns.resource.GunPackVersions.VersionParsingException;
import com.tacz.guns.util.GetJarResources;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackMetadataResources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.util.InclusiveRange;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforgespi.language.IModInfo;
import net.neoforged.neoforgespi.locating.IModFile;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Marker;
import org.slf4j.MarkerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.stream.Stream;
import java.util.zip.ZipFile;

/**
 * 枪包资源仓库（1.2.0 姊妹线 {@code GunPackLoader} 的 NeoForge 移植）。
 * <p>
 * 与 1.1.8 的差异：
 * <ul>
 *   <li>依赖校验改用 {@link GunPackVersions}（Maven 区间 + Fabric 风格谓词，minecraft 版本只作告警）；</li>
 *   <li>支持按 MC 版本选择的 overlay（{@link GunPackOverlayResolver}），并记录「需要转换」的枪包；</li>
 *   <li>资源在 {@code openResources} 里惰性打开，每个 zip mount 只有 {@link GunPackOverlayResolver#open} 一个关闭者。</li>
 * </ul>
 */
public enum GunPackLoader implements RepositorySource {
    INSTANCE;

    private static final Marker MARKER = MarkerFactory.getMarker("GunPackFinder");
    private boolean firstLoad = true;
    private volatile List<String> serverWarnings = List.of(), clientWarnings = List.of();

    public List<String> getPacksNeedingConversion(PackType type) {
        return type == PackType.SERVER_DATA ? serverWarnings : clientWarnings;
    }

    public static boolean needsConversion(String required, Version minecraft, List<String> overlays) throws VersionParsingException {
        return required != null && !GunPackVersions.matches(required, minecraft) && overlays.isEmpty();
    }

    /** Capture the repository's type; the two repositories coexist on an integrated server. */
    public static RepositorySource forType(PackType type) {
        return output -> INSTANCE.loadPacks(output, type);
    }

    @Override
    public void loadPacks(Consumer<Pack> pOnLoad) {
        // 作为 RepositorySource 被直接调用时拿不到 PackType，默认按 SERVER_DATA（配方管理器需要的那个）。
        loadPacks(pOnLoad, PackType.SERVER_DATA);
    }

    /** Entry point that knows which PackType the caller needs. */
    public void loadPacksForType(Consumer<Pack> pOnLoad, PackType packType) {
        loadPacks(pOnLoad, packType);
    }

    private void loadPacks(Consumer<Pack> output, PackType type) {
        Pack pack = discoverExtensions(type);
        if (pack != null) {
            output.accept(pack);
        }
    }

    private synchronized void prepareDirectory(Path root) throws IOException {
        Files.createDirectories(root);
        if (firstLoad && !PreLoadConfig.override.get()) {
            for (ResourceManager.ExtraEntry entry : ResourceManager.EXTRA_ENTRIES) {
                GetJarResources.copyModDirectory(entry.modMainClass(), entry.srcPath(), root, entry.extraDirName());
            }
        }
        firstLoad = false;
    }

    private Pack discoverExtensions(PackType type) {
        Path root = FMLPaths.GAMEDIR.get().resolve("tacz");
        List<GunPack> packs = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        try {
            prepareDirectory(root);
            Version minecraft = Version.parse(SharedConstants.getCurrentVersion().name());
            try (var paths = Files.list(root)) {
                for (Path path : paths.sorted().toList()) {
                    if (!Files.isDirectory(path) && !path.toString().endsWith(".zip")) continue;
                    try {
                        var meta = readMeta(path);
                        if (meta == null || meta.getName() == null || meta.getName().isBlank()) throw new IOException("Missing namespace");
                        if (!GunPackVersions.dependenciesMatch(meta.getDependencies(), true)) {
                            GunMod.LOGGER.warn(MARKER, "Skipping gun pack {}: mod dependency mismatch", path.getFileName());
                            continue;
                        }
                        var requiredMc = meta.getDependencies() == null ? null : meta.getDependencies().get("minecraft");
                        if (requiredMc != null && !GunPackVersions.matches(requiredMc, minecraft)) {
                            GunMod.LOGGER.warn(MARKER, "Gun pack {} does not declare support for Minecraft {} ({}); trying its base and matching overlays",
                                    path.getFileName(), minecraft, requiredMc);
                        }
                        var overlays = GunPackOverlayResolver.resolve(meta, minecraft);
                        if (needsConversion(requiredMc, minecraft, overlays)) warnings.add(path.getFileName().toString());
                        packs.add(new GunPack(path, meta.getName(), overlays));
                    } catch (IOException | JsonParseException | VersionParsingException | IllegalArgumentException e) {
                        GunMod.LOGGER.warn(MARKER, "Skipping gun pack {}: {}", path, e.toString());
                    }
                }
            }
        } catch (IOException | VersionParsingException e) {
            GunMod.LOGGER.error(MARKER, "Failed to scan gun packs at {}", root, e);
            return null;
        }
        if (type == PackType.SERVER_DATA) serverWarnings = List.copyOf(warnings);
        else clientWarnings = List.copyOf(warnings);
        GunMod.LOGGER.info(MARKER, "Found {} possible gunpack(s) in {}", packs.size(), root);
        var location = new PackLocationInfo("tacz_resources", Component.literal("TACZ Resources"), PackSource.BUILT_IN, Optional.empty());
        var meta = new PackMetadataSection(Component.translatable("tacz.resources.modresources"),
                new InclusiveRange<>(SharedConstants.getCurrentVersion().packVersion(type)));
        return Pack.readMetaAndCreate(location, supplier(meta, packs), type, new PackSelectionConfig(true, Pack.Position.BOTTOM, false));
    }

    /**
     * 26.3: ResourcesSupplier 从 openPrimary/openFull 改成 openMetadata/openResources。
     * openMetadata 只用来读 pack.mcmeta（Pack.readMetaAndCreate 读完立刻关闭），
     * openResources 返回真正参与资源查找的 pack 流——枪包在这里才被打开。
     */
    static Pack.ResourcesSupplier supplier(PackMetadataSection meta, List<GunPack> packs) {
        return new Pack.ResourcesSupplier() {
            private DelegatingPackResources resources(PackLocationInfo info, List<List<PackResources>> layers) {
                return new DelegatingPackResources(info.id(), meta, layers) {
                    @Override
                    public IoSupplier<InputStream> getRootResource(String... paths) {
                        if (paths.length == 1 && "pack.png".equals(paths[0])) {
                            Path icon = getModIcon(GunMod.MOD_ID);
                            if (icon != null) return IoSupplier.create(icon);
                        }
                        return null;
                    }
                };
            }

            @Override
            public PackMetadataResources openMetadata(PackLocationInfo info) {
                return resources(info, List.of()); // Pack.readMetaAndCreate closes this immediately
            }

            @Override
            public Stream<PackResources> openResources(PackLocationInfo info, Pack.Metadata metadata) {
                List<List<PackResources>> layers = new ArrayList<>();
                try {
                    for (GunPack pack : packs) {
                        try {
                            layers.add(GunPackOverlayResolver.open(pack.path, pack.name, pack.overlays));
                        } catch (IOException | RuntimeException e) {
                            GunMod.LOGGER.warn(MARKER, "Skipping unreadable gun pack {}: {}", pack.path, e.toString());
                        }
                    }
                    return Stream.of(resources(info, layers));
                } catch (RuntimeException | Error e) {
                    layers.forEach(pack -> pack.forEach(PackResources::close));
                    throw e;
                }
            }
        };
    }

    static PackMeta readMeta(Path path) throws IOException {
        if (Files.isDirectory(path)) {
            try (var reader = Files.newBufferedReader(path.resolve("gunpack.meta.json"))) {
                return CommonAssetsManager.GSON.fromJson(reader, PackMeta.class);
            }
        }
        try (var zip = new ZipFile(path.toFile())) {
            var entry = zip.getEntry("gunpack.meta.json");
            if (entry == null) throw new IOException("No gunpack.meta.json at archive root");
            try (var reader = new InputStreamReader(zip.getInputStream(entry), StandardCharsets.UTF_8)) {
                return CommonAssetsManager.GSON.fromJson(reader, PackMeta.class);
            }
        }
    }

    public static @Nullable Path getModIcon(String modId) {
        Optional<? extends ModContainer> m = ModList.get().getModContainerById(modId);
        if (m.isPresent()) {
            IModInfo mod = m.get().getModInfo();
            IModFile file = mod.getOwningFile().getFile();
            if (file != null) {
                Path logoPath = file.getFilePath().resolve("icon.png");
                if (Files.exists(logoPath)) {
                    return logoPath;
                }
            }
        }
        return null;
    }

    public record GunPack(Path path, String name, List<String> overlays) {
        public GunPack(Path path, String name) {
            this(path, name, List.of());
        }
    }
}
