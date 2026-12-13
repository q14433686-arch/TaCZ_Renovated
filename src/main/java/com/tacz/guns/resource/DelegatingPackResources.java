package com.tacz.guns.resource;

import com.tacz.guns.crafting.RecipeCompat;
import com.tacz.guns.resource.filter.RecipeFilter;
import com.tacz.guns.util.AttachmentTagLayers;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** An aggregate of packs, each containing highest-priority overlay first and base last. */
public class DelegatingPackResources extends AbstractPackResources {
    private final PackMetadataSection packMeta;
    private final List<List<PackResources>> layersByPack;
    private final List<PackResources> delegates;
    private final Map<String, List<PackResources>> namespacesAssets;
    private final Map<String, List<PackResources>> namespacesData;

    public DelegatingPackResources(String packId, boolean isBuiltin, PackMetadataSection packMeta, List<? extends PackResources> packs) {
        this(packId, packMeta, packs.stream().map(p -> List.<PackResources>of(p)).toList());
    }

    public DelegatingPackResources(String packId, PackMetadataSection packMeta, List<List<PackResources>> layers) {
        super(new PackLocationInfo(packId, Component.literal(packId), PackSource.DEFAULT, Optional.empty()));
        this.packMeta = packMeta;
        this.layersByPack = layers.stream().map(List::copyOf).toList();
        this.delegates = layersByPack.stream().flatMap(List::stream).toList();
        this.namespacesAssets = buildNamespaceMap(PackType.CLIENT_RESOURCES);
        this.namespacesData = buildNamespaceMap(PackType.SERVER_DATA);
    }

    private Map<String, List<PackResources>> buildNamespaceMap(PackType type) {
        Map<String, List<PackResources>> map = new HashMap<>();
        for (PackResources pack : delegates) {
            for (String namespace : pack.getNamespaces(type)) {
                map.computeIfAbsent(namespace, k -> new ArrayList<>()).add(pack);
            }
        }
        map.replaceAll((k, list) -> List.copyOf(list));
        return Map.copyOf(map);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    @Override
    public <T> T getMetadataSection(MetadataSectionType<T> deserializer) throws IOException {
        return deserializer.name().equals("pack") ? (T) this.packMeta : null;
    }

    /** List once per ID, with the same winning layer as getResource. */
    @Override
    public void listResources(PackType type, String namespace, String paths, ResourceOutput output) {
        Map<Identifier, IoSupplier<InputStream>> ids = new LinkedHashMap<>();
        String legacyRecipePath = type == PackType.SERVER_DATA
                ? (paths.isEmpty() ? "recipes" : RecipeCompat.toLegacyRecipesDirectory(paths)) : null;
        List<String> legacyDataPaths = type == PackType.SERVER_DATA ? LegacyGunPackPaths.legacyDirectories(paths) : List.of();
        for (PackResources delegate : candidates(type, namespace)) {
            delegate.listResources(type, namespace, paths, ids::putIfAbsent);
            for (String legacyDataPath : legacyDataPaths) {
                delegate.listResources(type, namespace, legacyDataPath, (id, supplier) -> {
                    String modern = LegacyGunPackPaths.modern(id.getPath());
                    if (modern != null) ids.putIfAbsent(id.withPath(modern), supplier);
                });
            }
            if (legacyRecipePath != null) {
                delegate.listResources(type, namespace, legacyRecipePath, (id, supplier) -> {
                    Identifier modern = RecipeCompat.remapRecipesToRecipe(id);
                    // TACZ workbench recipes remain on their original plural path.
                    if (modern != null && LegacyGunPackRecipeMigrator.migrateLegacyVanillaRecipe(modern, supplier) != null) {
                        ids.putIfAbsent(modern, supplier);
                    }
                });
            }
        }
        for (Identifier id : ids.keySet()) {
            IoSupplier<InputStream> winner = getResource(type, id);
            if (winner != null) output.accept(id, winner);
        }
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        return type == PackType.CLIENT_RESOURCES ? namespacesAssets.keySet() : namespacesData.keySet();
    }

    @Override
    public void close() {
        delegates.forEach(PackResources::close);
    }

    @Nullable
    @Override
    public IoSupplier<InputStream> getRootResource(String... paths) { return null; }

    @Nullable
    @Override
    public IoSupplier<InputStream> getResource(PackType type, Identifier location) {
        if (isRecipeFilter(type, location)) {
            List<IoSupplier<InputStream>> parts = new ArrayList<>();
            for (var layers : layersByPack) {
                for (var layer : layers) {
                    var part = layer.getResource(type, location);
                    if (part != null) { parts.add(part); break; }
                }
            }
            if (parts.isEmpty()) return null;
            return parts.size() == 1 ? parts.getFirst() : () -> RecipeFilter.mergeLayers(location, parts);
        }
        if (isAttachmentTag(type, location)) {
            List<IoSupplier<InputStream>> parts = candidates(type, location.getNamespace()).stream()
                    .map(layer -> layer.getResource(type, location)).filter(java.util.Objects::nonNull).toList();
            return parts.isEmpty() ? null : () -> AttachmentTagLayers.merge(location.toString(), parts);
        }

        Identifier legacyRecipe = type == PackType.SERVER_DATA ? RecipeCompat.toLegacyRecipesLocation(location) : null;
        String legacyData = type == PackType.SERVER_DATA ? LegacyGunPackPaths.legacy(location.getPath()) : null;
        for (PackResources pack : candidates(type, location.getNamespace())) {
            IoSupplier<InputStream> current = pack.getResource(type, location);
            if (current != null) {
                if (type == PackType.CLIENT_RESOURCES && GunPackLangCompat.isLangFile(location)) {
                    return GunPackLangCompat.wrap(GunPackLangCompat.describe(pack), location, current);
                }
                if (type == PackType.SERVER_DATA && location.getPath().startsWith("recipe/")) {
                    return LegacyGunPackRecipeMigrator.migrate(location, current);
                }
                return current;
            }
            if (legacyData != null) {
                IoSupplier<InputStream> legacy = pack.getResource(type, location.withPath(legacyData));
                if (legacy != null) return legacy;
            }
            if (legacyRecipe != null) {
                IoSupplier<InputStream> legacy = pack.getResource(type, legacyRecipe);
                if (legacy != null) {
                    IoSupplier<InputStream> converted = LegacyGunPackRecipeMigrator.migrateLegacyVanillaRecipe(location, legacy);
                    if (converted != null) return converted;
                }
            }
        }
        return null;
    }

    @Nullable
    public Collection<PackResources> getChildren() { return delegates; }

    private List<PackResources> candidates(PackType type, String namespace) {
        Map<String, List<PackResources>> map = type == PackType.CLIENT_RESOURCES ? namespacesAssets : namespacesData;
        return map.getOrDefault(namespace, List.of());
    }

    private static boolean isRecipeFilter(PackType type, Identifier id) {
        return type == PackType.SERVER_DATA && id.getPath().startsWith("recipe_filters/") && id.getPath().endsWith(".json");
    }

    private static boolean isAttachmentTag(PackType type, Identifier id) {
        return type == PackType.SERVER_DATA && id.getPath().startsWith("tacz_tags/attachments/") && id.getPath().endsWith(".json");
    }

}
