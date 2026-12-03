package com.tacz.guns.resource;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import com.google.gson.JsonElement;
import com.tacz.guns.GunMod;
import cn.sh1rocu.tacz.util.GunPackLangCompat;
import com.tacz.guns.crafting.RecipeCompat;
import com.tacz.guns.resource.filter.RecipeFilter;
import com.tacz.guns.util.AttachmentTagLayers;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.AbstractPackMetadataResources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionType;
import net.minecraft.server.packs.metadata.pack.PackMetadataSection;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public class DelegatingPackResources extends AbstractPackMetadataResources implements PackResources {
    private final PackMetadataSection packMeta;
    /** 每个枪包一层列表：最高优先级的 overlay 在前，基础层在最后（1.2.0 分层模型）。 */
    private final List<List<PackResources>> gunPacks;
    private final List<PackResources> delegates;
    private final Map<String, List<PackResources>> namespacesAssets;
    private final Map<String, List<PackResources>> namespacesData;

    public DelegatingPackResources(String packId, boolean isBuiltin, PackMetadataSection packMeta, List<? extends PackResources> packs) {
        this(packId, packMeta, packs.stream().map(p -> List.<PackResources>of(p)).toList());
    }

    /** Each gun pack contributes its highest matching overlay, then its base if no overlay supplies the file. */
    public DelegatingPackResources(String packId, PackMetadataSection packMeta, List<List<PackResources>> gunPacks) {
        super(new PackLocationInfo(packId, Component.literal(packId), PackSource.DEFAULT, Optional.empty()));
        this.packMeta = packMeta;
        this.gunPacks = gunPacks.stream().map(List::copyOf).toList();
        this.delegates = this.gunPacks.stream().flatMap(List::stream).toList();
        this.namespacesAssets = this.buildNamespaceMap(PackType.CLIENT_RESOURCES, delegates);
        this.namespacesData = this.buildNamespaceMap(PackType.SERVER_DATA, delegates);
    }

    private Map<String, List<PackResources>> buildNamespaceMap(PackType type, List<PackResources> packList) {
        Map<String, List<PackResources>> map = new HashMap<>();
        for (PackResources pack : packList) {
            for (String namespace : pack.getNamespaces(type)) {
                map.computeIfAbsent(namespace, k -> new ArrayList<>()).add(pack);
            }
        }
        map.replaceAll((k, list) -> ImmutableList.copyOf(list));
        return ImmutableMap.copyOf(map);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    @Override
    public <T> T getMetadataSection(MetadataSectionType<T> deserializer) throws IOException {
        return deserializer.name().equals("pack") ? (T) this.packMeta : null;
    }

    @Override
    public void listResources(PackType type, String resourceNamespace, String paths, PackResources.ResourceOutput resourceOutput) {
        // 语言文件：经 GunPackLangCompat 保底，见该类注释
        // （26.3 起一个坏 lang JSON 会让 vanilla 放弃加载全部翻译）。
        // 1.2.0：同一 id 只发一次；recipe_filters / 配件标签改为发「合并后」的流。
        Set<Identifier> seen = new HashSet<>();
        PackResources.ResourceOutput emitOnce = (id, supplier) -> {
            if (!seen.add(id)) {
                return;
            }
            IoSupplier<InputStream> merged = (isAttachmentTag(type, id) || isRecipeFilter(type, id)) ? getResource(type, id) : null;
            resourceOutput.accept(id, merged != null ? merged : supplier);
        };
        for (PackResources delegate : this.delegates) {
            PackResources.ResourceOutput output = GunPackLangCompat.mayListLangFiles(paths)
                    ? GunPackLangCompat.wrapOutput(GunPackLangCompat.describe(delegate), emitOnce)
                    : emitOnce;
            delegate.listResources(type, resourceNamespace, paths, output);
        }
        // 26.1.2 RecipeManager no longer scans JSON itself: it copies the minecraft:recipe
        // datapack registry, whose FileToIdConverter only lists data/<ns>/recipe/.
        // Old gun packs still ship vanilla crafting JSONs under recipes/ (plural).
        // Expose those files at the singular path with codec-era JSON so survival
        // crafting and JEI/REI see them. Gun-smith-table recipes are left on recipes/
        // for TableRecipeManager.
        if (type == PackType.SERVER_DATA) {
            listLegacyVanillaRecipes(resourceNamespace, paths, resourceOutput);
        }
    }

    private void listLegacyVanillaRecipes(String resourceNamespace, String paths, PackResources.ResourceOutput resourceOutput) {
        String legacyPath = RecipeCompat.toLegacyRecipesDirectory(paths);
        if (legacyPath == null) {
            return;
        }
        int[] remapped = {0};
        for (PackResources delegate : this.delegates) {
            delegate.listResources(PackType.SERVER_DATA, resourceNamespace, legacyPath, (id, supplier) -> {
                Identifier remappedId = RecipeCompat.remapRecipesToRecipe(id);
                if (remappedId == null) {
                    return;
                }
                if (getDelegateResource(PackType.SERVER_DATA, remappedId) != null) {
                    return;
                }
                IoSupplier<InputStream> converted = convertLegacyVanillaRecipe(supplier);
                if (converted == null) {
                    return;
                }
                resourceOutput.accept(remappedId, converted);
                remapped[0]++;
            });
        }
        if (remapped[0] > 0) {
            GunMod.LOGGER.info("[TACZ] Remapped {} legacy recipes/ file(s) to recipe/ for namespace '{}'",
                    remapped[0], resourceNamespace);
        }
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        return type == PackType.CLIENT_RESOURCES ? namespacesAssets.keySet() : namespacesData.keySet();
    }

    @Override
    public void close() {
        for (PackResources pack : delegates) {
            pack.close();
        }
    }

    @Nullable
    @Override
    public IoSupplier<InputStream> getRootResource(String... paths) {
        // Root resources do not make sense here
        return null;
    }

    @Nullable
    @Override
    public IoSupplier<InputStream> getResource(PackType type, Identifier location) {
        // 1.2.0：工作台配方过滤器按「每个枪包取最高优先层」合并（黑名单仍然优先）。
        if (isRecipeFilter(type, location)) {
            List<IoSupplier<InputStream>> parts = new ArrayList<>();
            for (var pack : gunPacks) {
                for (var layer : pack) {
                    var part = layer.getResource(type, location);
                    if (part != null) {
                        parts.add(part);
                        break;
                    }
                }
            }
            if (parts.isEmpty()) return null;
            return parts.size() == 1 ? parts.getFirst() : () -> RecipeFilter.mergeLayers(location, parts);
        }
        // 1.2.0：配件标签是「加法」语义，所有提供该文件的层都要合并。
        if (isAttachmentTag(type, location)) {
            List<IoSupplier<InputStream>> parts = new ArrayList<>();
            for (PackResources pack : getCandidatePacks(type, location.getNamespace())) {
                var part = pack.getResource(type, location);
                if (part != null) parts.add(part);
            }
            if (parts.isEmpty()) return null;
            return () -> AttachmentTagLayers.merge(location.toString(), parts);
        }
        // 主查找内联（而非走 getDelegateResource）：lang 文件保底需要知道"是哪个子包
        // 提供的这份文件"，GunPackLangCompat 的 WARN 靠它指出枪包身份
        // （26.3 起任一枪包的坏 lang JSON 会让 vanilla 放弃加载全部翻译）。
        for (PackResources pack : getCandidatePacks(type, location.getNamespace())) {
            IoSupplier<InputStream> ioSupplier = pack.getResource(type, location);
            if (ioSupplier != null) {
                if (GunPackLangCompat.isLangFile(location)) {
                    return GunPackLangCompat.wrap(GunPackLangCompat.describe(pack), location, ioSupplier);
                }
                return ioSupplier;
            }
        }
        if (type != PackType.SERVER_DATA) {
            return null;
        }
        Identifier legacy = RecipeCompat.toLegacyRecipesLocation(location);
        if (legacy == null) {
            return null;
        }
        IoSupplier<InputStream> legacySupplier = getDelegateResource(type, legacy);
        if (legacySupplier == null) {
            return null;
        }
        return convertLegacyVanillaRecipe(legacySupplier);
    }

    private static boolean isRecipeFilter(PackType type, Identifier id) {
        return type == PackType.SERVER_DATA && id.getPath().startsWith("recipe_filters/") && id.getPath().endsWith(".json");
    }

    private static boolean isAttachmentTag(PackType type, Identifier id) {
        return type == PackType.SERVER_DATA && id.getPath().startsWith("tacz_tags/attachments/")
                && id.getPath().endsWith(".json");
    }

    @Nullable
    public Collection<PackResources> getChildren() {
        return delegates;
    }

    @Nullable
    private IoSupplier<InputStream> getDelegateResource(PackType type, Identifier location) {
        for (PackResources pack : getCandidatePacks(type, location.getNamespace())) {
            IoSupplier<InputStream> ioSupplier = pack.getResource(type, location);
            if (ioSupplier != null) {
                return ioSupplier;
            }
        }
        return null;
    }

    private List<PackResources> getCandidatePacks(PackType type, String namespace) {
        Map<String, List<PackResources>> map = type == PackType.CLIENT_RESOURCES ? namespacesAssets : namespacesData;
        List<PackResources> packsWithNamespace = map.get(namespace);
        return packsWithNamespace == null ? Collections.emptyList() : packsWithNamespace;
    }

    /**
     * Parse a legacy {@code recipes/} JSON, keep only vanilla shaped/shapeless crafting,
     * and rewrite it to the 26.x codec form. Returns {@code null} for gun-smith-table
     * recipes (those stay on the plural path).
     */
    @Nullable
    private static IoSupplier<InputStream> convertLegacyVanillaRecipe(IoSupplier<InputStream> original) {
        JsonElement converted;
        try (InputStream in = original.get();
             InputStreamReader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            converted = RecipeCompat.convertLegacyVanillaRecipe(RecipeCompat.parseLenient(reader));
        } catch (Exception e) {
            return null;
        }
        if (converted == null) {
            return null;
        }
        byte[] bytes = converted.toString().getBytes(StandardCharsets.UTF_8);
        return () -> new ByteArrayInputStream(bytes);
    }
}
