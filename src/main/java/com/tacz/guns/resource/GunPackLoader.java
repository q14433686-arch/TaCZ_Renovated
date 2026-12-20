package com.tacz.guns.resource;

import com.google.gson.JsonParseException;
import com.tacz.guns.GunMod;
import com.tacz.guns.api.resource.ResourceManager;
import com.tacz.guns.config.PreLoadConfig;
import com.tacz.guns.util.GetJarResources;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.pack.PackFormat;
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
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.zip.ZipFile;

/** Discovers external gun packs separately for the client and server repositories. */
public enum GunPackLoader implements RepositorySource {
    INSTANCE;
    private static final Marker MARKER = MarkerFactory.getMarker("GunPackFinder");
    private boolean firstLoad = true;
    private volatile List<String> serverWarnings = List.of();
    private volatile List<String> clientWarnings = List.of();

    @Override
    public void loadPacks(Consumer<Pack> output) {
        // The actual NeoForge registration captures its PackType in CommonRegistry.
        loadPacksForType(output, PackType.SERVER_DATA);
    }

    public void loadPacksForType(Consumer<Pack> output, PackType type) {
        Pack pack = discoverExtensions(type);
        if (pack != null) output.accept(pack);
    }

    /** Capture the repository's type; the two repositories coexist on an integrated server. */
    public static RepositorySource forType(PackType type) {
        return output -> INSTANCE.loadPacksForType(output, type);
    }

    public List<String> getPacksNeedingConversion(PackType type) {
        return type == PackType.SERVER_DATA ? serverWarnings : clientWarnings;
    }

    static boolean needsConversion(@Nullable String required, String minecraft, List<String> overlays) {
        return required != null && !GunPackVersionPredicate.matches(required, minecraft) && overlays.isEmpty();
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
        String minecraft = SharedConstants.getCurrentVersion().name();
        try {
            prepareDirectory(root);
            try (var paths = Files.list(root)) {
                // A stable order is important when two independent packs define the same ID.
                for (Path path : paths.sorted().toList()) {
                    if (!Files.isDirectory(path) && !path.toString().endsWith(".zip")) continue;
                    try {
                        PackMeta meta = readMeta(path);
                        if (meta == null || meta.getName() == null || meta.getName().isBlank()) {
                            throw new IllegalArgumentException("Missing namespace");
                        }
                        if (!dependenciesMatch(meta.getDependencies(), true)) {
                            GunMod.LOGGER.warn(MARKER, "Skipping gun pack {}: mod dependency mismatch", path.getFileName());
                            continue;
                        }
                        String requiredMc = meta.getDependencies() == null ? null : meta.getDependencies().get("minecraft");
                        List<String> overlays = GunPackOverlayResolver.resolve(meta, minecraft);
                        if (requiredMc != null && !GunPackVersionPredicate.matches(requiredMc, minecraft)) {
                            GunMod.LOGGER.warn(MARKER, "Gun pack {} declares Minecraft {} (running {}); trying its base and matching overlays",
                                    path.getFileName(), requiredMc, minecraft);
                        }
                        if (needsConversion(requiredMc, minecraft, overlays)) warnings.add(path.getFileName().toString());
                        packs.add(new GunPack(path, meta.getName(), overlays));
                    } catch (IOException | JsonParseException | IllegalArgumentException e) {
                        GunMod.LOGGER.warn(MARKER, "Skipping invalid gun pack {}: {}", path, e.toString());
                    }
                }
            }
        } catch (IOException e) {
            GunMod.LOGGER.error(MARKER, "Failed to scan gun packs at {}", root, e);
            return null;
        }
        if (type == PackType.SERVER_DATA) serverWarnings = List.copyOf(warnings);
        else clientWarnings = List.copyOf(warnings);
        GunMod.LOGGER.info(MARKER, "Found {} possible gun pack(s) in {}", packs.size(), root);
        PackFormat format = SharedConstants.getCurrentVersion().packVersion(type);
        PackLocationInfo location = new PackLocationInfo("tacz_resources", Component.literal("TACZ Resources"), PackSource.BUILT_IN, Optional.empty());
        PackMetadataSection meta = new PackMetadataSection(Component.translatable("tacz.resources.modresources"), new InclusiveRange<>(format));
        return Pack.readMetaAndCreate(location, supplier(meta, packs), type, new PackSelectionConfig(true, Pack.Position.BOTTOM, false));
    }

    /** Metadata probes must not close the independent ZIP mounts used by full resources. */
    static Pack.ResourcesSupplier supplier(PackMetadataSection meta, List<GunPack> packs) {
        List<GunPack> snapshot = List.copyOf(packs);
        return new Pack.ResourcesSupplier() {
            private DelegatingPackResources resources(PackLocationInfo info, List<List<PackResources>> layers) {
                return new DelegatingPackResources(info.id(), meta, layers) {
                    @Override public IoSupplier<InputStream> getRootResource(String... paths) {
                        if (paths.length == 1 && "pack.png".equals(paths[0])) {
                            Path icon = getModIcon(GunMod.MOD_ID);
                            if (icon != null) return IoSupplier.create(icon);
                        }
                        return null;
                    }
                };
            }

            @Override public PackResources openPrimary(PackLocationInfo info) {
                return resources(info, List.of());
            }

            @Override public PackResources openFull(PackLocationInfo info, Pack.Metadata metadata) {
                List<List<PackResources>> layers = new ArrayList<>();
                try {
                    for (GunPack pack : snapshot) {
                        try {
                            layers.add(GunPackOverlayResolver.open(pack.path(), pack.name(), pack.overlays()));
                        } catch (IOException | RuntimeException e) {
                            GunMod.LOGGER.warn(MARKER, "Skipping unreadable gun pack {}: {}", pack.path(), e.toString());
                        }
                    }
                    return resources(info, layers);
                } catch (RuntimeException | Error e) {
                    layers.forEach(pack -> pack.forEach(PackResources::close));
                    throw e;
                }
            }
        };
    }

    static PackMeta readMeta(Path path) throws IOException {
        if (Files.isDirectory(path)) {
            try (var reader = Files.newBufferedReader(path.resolve("gunpack.meta.json"), StandardCharsets.UTF_8)) {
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

    /** The new metadata's Minecraft constraint is advisory; mod dependencies remain mandatory. */
    static boolean dependenciesMatch(@Nullable Map<String, String> dependencies, boolean advisoryMinecraft) {
        if (dependencies == null) return true;
        for (var dependency : dependencies.entrySet()) {
            if (advisoryMinecraft && "minecraft".equals(dependency.getKey())) continue;
            if (!modVersionMatch(dependency.getKey(), dependency.getValue())) return false;
        }
        return true;
    }

    static boolean modVersionMatch(String modId, String range) {
        String actual;
        if ("minecraft".equals(modId)) {
            actual = SharedConstants.getCurrentVersion().name();
        } else if ("lrtactical".equals(modId)) {
            // Preserve this branch's existing version for its bundled integration, not TaCZ's version.
            actual = "0.3.0";
        } else {
            actual = ModList.get().getModContainerById(modId)
                    .map(mod -> mod.getModInfo().getVersion().toString()).orElse(null);
        }
        return actual != null && GunPackVersionPredicate.matches(range, actual);
    }

    public static @Nullable Path getModIcon(String modId) {
        Optional<? extends ModContainer> m = ModList.get().getModContainerById(modId);
        if (m.isPresent()) {
            IModInfo mod = m.get().getModInfo();
            IModFile file = mod.getOwningFile().getFile();
            if (file != null) {
                Path logoPath = file.getFilePath().resolve("icon.png");
                if (Files.exists(logoPath)) return logoPath;
            }
        }
        return null;
    }

    public record GunPack(Path path, String name, List<String> overlays) {
        public GunPack {
            overlays = List.copyOf(overlays);
        }
        public GunPack(Path path, String name) { this(path, name, List.of()); }
    }
}
