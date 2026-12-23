package com.tacz.guns.resource;

import com.google.gson.JsonParseException;
import com.tacz.guns.GunMod;
import com.tacz.guns.api.resource.ResourceManager;
import com.tacz.guns.config.PreLoadConfig;
import com.tacz.guns.util.GetJarResources;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.FilePackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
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
import org.apache.maven.artifact.versioning.ArtifactVersion;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
import org.apache.maven.artifact.versioning.InvalidVersionSpecificationException;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Marker;
import org.slf4j.MarkerFactory;

import java.io.File;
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
import java.util.zip.ZipFile;

/**
 * 26.1.2 pack APIs from Fabric semantics; loader paths/version from NeoForge 26.1.
 * Evidence: PathPackResources.PathResourcesSupplier(Path)#openPrimary(PackLocationInfo) ①
 * FilePackResources.FileResourcesSupplier ①
 * PackMetadataSection(Component, InclusiveRange&lt;PackFormat&gt;) ①
 * WorldVersion#packVersion(PackType) ①
 * Pack.readMetaAndCreate(PackLocationInfo, ResourcesSupplier, PackType, PackSelectionConfig) ①
 * Pack.ResourcesSupplier#openPrimary(PackLocationInfo) + #openFull(PackLocationInfo, Pack.Metadata) ①
 * FMLPaths.GAMEDIR ② loader-11.0.15
 *
 * <p>1.2.0 scan semantics (sister line {@code 05232859}): deterministic sorted scan, unified
 * directory/ZIP meta reader, namespace validation, advisory {@code minecraft} predicate
 * (warn instead of skip), per-type packs-needing-conversion warnings. Overlay layers, the
 * nested delegating aggregate and the converter command land in a later batch — see
 * docs/records/PORT_120_TO_12111_20261223.md.</p>
 */
public enum GunPackLoader implements RepositorySource {
    INSTANCE;
    private static final Marker MARKER = MarkerFactory.getMarker("GunPackFinder");
    private boolean firstLoad = true;
    private volatile List<String> serverWarnings = List.of(), clientWarnings = List.of();

    /**
     * Packs whose declared Minecraft range does not match this build. Consumed by the
     * /tacz convert check flow (the converter command lands in a later batch).
     */
    public List<String> getPacksNeedingConversion(PackType type) {
        return type == PackType.SERVER_DATA ? serverWarnings : clientWarnings;
    }

    /**
     * A pack whose minecraft predicate does not match this build may need conversion.
     * The sister line additionally requires "no matching overlays"; this line has no
     * overlay layers yet, so the condition reduces to the predicate mismatch.
     */
    static boolean needsConversion(String required, ArtifactVersion minecraft) {
        if (required == null) {
            return false;
        }
        try {
            return !GunPackVersions.matches(required, minecraft);
        } catch (InvalidVersionSpecificationException | IllegalArgumentException e) {
            return false; // a malformed predicate is reported by the dependency scan, not here
        }
    }

    @Override
    public void loadPacks(Consumer<Pack> pOnLoad) {
        // This path is taken when a repository calls loadPacks on us as a
        // RepositorySource.  We cannot know the PackType here, so we default
        // to SERVER_DATA (what the RecipeManager needs).  The per-type entry
        // point loadPacksForType is preferred and is used by the
        // AddPackFindersEvent handler in CommonRegistry.
        loadPacksForType(pOnLoad, PackType.SERVER_DATA);
    }

    /**
     * Entry point that knows which PackType the caller needs.
     * Used by the AddPackFindersEvent handler which captures
     * event.getPackType() in a closure instead of relying on a
     * mutable singleton field that can be overwritten by a later
     * event firing for the other PackType.
     */
    public void loadPacksForType(Consumer<Pack> pOnLoad, PackType packType) {
        Pack extensionsPack = discoverExtensions(packType);
        if (extensionsPack != null) {
            pOnLoad.accept(extensionsPack);
        }
    }

    /** Directory init + first-load default-pack export; serialized like the sister line's prepareDirectory. */
    private synchronized boolean prepareDirectory(Path resourcePacksPath) {
        File folder = resourcePacksPath.toFile();
        if (!folder.isDirectory()) {
            try {
                Files.createDirectories(folder.toPath());
            } catch (Exception e) {
                GunMod.LOGGER.warn(MARKER, "Failed to init tacz resource directory...", e);
                return false;
            }
        }
        if (firstLoad) {
            if (!PreLoadConfig.override.get()) {
                for (ResourceManager.ExtraEntry entry : ResourceManager.EXTRA_ENTRIES) {
                    GetJarResources.copyModDirectory(entry.modMainClass(), entry.srcPath(), resourcePacksPath, entry.extraDirName());
                }
            }
            firstLoad = false;
        }
        return true;
    }

    private Pack discoverExtensions(PackType packType) {
        GunMod.LOGGER.info(MARKER, "discoverExtensions called with packType={}, firstLoad={}", packType, firstLoad);
        Path resourcePacksPath = FMLPaths.GAMEDIR.get().resolve("tacz");
        if (!prepareDirectory(resourcePacksPath)) {
            return null;
        }

        GunMod.LOGGER.info(MARKER, "Start scanning for gun packs in {}", resourcePacksPath);
        List<GunPack> gunPacks = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        ArtifactVersion minecraft = new DefaultArtifactVersion(SharedConstants.getCurrentVersion().name());
        // Deterministic scan order (sister 1.2.0): filesystem order is not stable across machines.
        try (var paths = Files.list(resourcePacksPath)) {
            for (Path path : paths.sorted().toList()) {
                if (!Files.isDirectory(path) && !path.toString().endsWith(".zip")) {
                    continue;
                }
                try {
                    PackMeta meta = readMeta(path);
                    if (meta == null || meta.getName() == null || meta.getName().isBlank()) {
                        throw new IOException("Missing namespace");
                    }
                    // Non-minecraft dependencies stay hard (skip the pack); minecraft is advisory.
                    if (!GunPackVersions.dependenciesMatch(meta.getDependencies(), true)) {
                        GunMod.LOGGER.warn(MARKER, "Skipping gun pack {}: mod dependency mismatch", path.getFileName());
                        continue;
                    }
                    String requiredMc = meta.getDependencies() == null ? null : meta.getDependencies().get("minecraft");
                    if (requiredMc != null && !GunPackVersions.matches(requiredMc, minecraft)) {
                        GunMod.LOGGER.warn(MARKER, "Gun pack {} does not declare support for Minecraft {} ({}); loading its base resources",
                                path.getFileName(), minecraft, requiredMc);
                    }
                    if (needsConversion(requiredMc, minecraft)) {
                        warnings.add(path.getFileName().toString());
                    }
                    gunPacks.add(new GunPack(path, meta.getName(), GunPackOverlayResolver.resolve(meta, minecraft)));
                    GunMod.LOGGER.info(MARKER, "- {}, Main namespace: {}", path.getFileName(), meta.getName());
                } catch (IOException | JsonParseException | InvalidVersionSpecificationException | IllegalArgumentException e) {
                    GunMod.LOGGER.warn(MARKER, "Skipping gun pack {}: {}", path, e.toString());
                }
            }
        } catch (IOException e) {
            GunMod.LOGGER.error(MARKER, "Failed to scan extensions from {}. Error: {}", resourcePacksPath, e);
        }
        if (packType == PackType.SERVER_DATA) {
            serverWarnings = List.copyOf(warnings);
        } else {
            clientWarnings = List.copyOf(warnings);
        }

        GunMod.LOGGER.info(MARKER, "Found {} possible gunpack(s) and added them to resource set.", gunPacks.size());
        List<PackResources> extensionPacks = new ArrayList<>();

        for (GunPack gunPack : gunPacks) {
            try {
                if (gunPack.overlays().isEmpty()) {
                    // No overlays: unchanged single-open path (proven supplier idiom).
                    PackResources packResources;
                    if (Files.isDirectory(gunPack.path)) {
                        packResources = new PathPackResources.PathResourcesSupplier(gunPack.path)
                                .openPrimary(new PackLocationInfo(gunPack.name, Component.literal(gunPack.name), PackSource.BUILT_IN, Optional.empty()));
                    } else {
                        packResources = new FilePackResources.FileResourcesSupplier(gunPack.path)
                                .openPrimary(new PackLocationInfo(gunPack.name, Component.literal(gunPack.name), PackSource.BUILT_IN, Optional.empty()));
                    }
                    extensionPacks.add(packResources);
                } else {
                    // Overlay layers (sister ordering: selected reversed, base last); base owns the ZIP close.
                    extensionPacks.addAll(GunPackOverlayResolver.open(gunPack.path, gunPack.name(), gunPack.overlays()));
                }
            } catch (IOException | RuntimeException e) {
                // A pack that fails to open (missing overlay, bad ZIP, traversal) is skipped, not fatal.
                GunMod.LOGGER.warn(MARKER, "Skipping gun pack {}: failed to open resources", gunPack.path(), e);
            }
        }

        PackFormat format = SharedConstants.getCurrentVersion().packVersion(packType);
        PackLocationInfo location = new PackLocationInfo("tacz_resources", Component.literal("TACZ Resources"), PackSource.BUILT_IN, Optional.empty());
        PackMetadataSection meta = new PackMetadataSection(
                Component.translatable("tacz.resources.modresources"),
                new InclusiveRange<>(format));
        DelegatingPackResources pack = new DelegatingPackResources("tacz_resources", false, meta, extensionPacks) {
            public IoSupplier<InputStream> getRootResource(String... paths) {
                if (paths.length == 1 && paths[0].equals("pack.png")) {
                    Path logoPath = getModIcon("tacz");
                    if (logoPath != null) {
                        return IoSupplier.create(logoPath);
                    }
                }
                return null;
            }
        };
        Pack.ResourcesSupplier resourcesSupplier = new Pack.ResourcesSupplier() {
            @Override
            public PackResources openPrimary(PackLocationInfo locationInfo) {
                return pack;
            }

            @Override
            public PackResources openFull(PackLocationInfo locationInfo, Pack.Metadata metadata) {
                return openPrimary(locationInfo);
            }
        };
        return Pack.readMetaAndCreate(location, resourcesSupplier, packType, new PackSelectionConfig(true, Pack.Position.BOTTOM, false));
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

    /** Unified gunpack.meta.json reader for directory and ZIP packs (sister 1.2.0). */
    static PackMeta readMeta(Path path) throws IOException {
        if (Files.isDirectory(path)) {
            try (var reader = Files.newBufferedReader(path.resolve("gunpack.meta.json"))) {
                return CommonAssetsManager.GSON.fromJson(reader, PackMeta.class);
            }
        }
        try (var zip = new ZipFile(path.toFile())) {
            var entry = zip.getEntry("gunpack.meta.json");
            if (entry == null) {
                throw new IOException("No gunpack.meta.json at archive root");
            }
            try (var reader = new InputStreamReader(zip.getInputStream(entry), StandardCharsets.UTF_8)) {
                return CommonAssetsManager.GSON.fromJson(reader, PackMeta.class);
            }
        }
    }

    /**
     * Charter 7.4: gun packs check {@code >=1.1.8}. Mod version uses {@code +} build metadata.
     * Matching now lives in {@link GunPackVersions} (which strips {@code +...} before the Maven
     * compare); this entry point is kept for the legacy pack.json checker (VersionChecker).
     */
    static boolean modVersionMatch(String modId, String version) throws InvalidVersionSpecificationException {
        return GunPackVersions.modVersionMatches(modId, version);
    }

    public record GunPack(Path path, String name, List<String> overlays) {
    }
}
