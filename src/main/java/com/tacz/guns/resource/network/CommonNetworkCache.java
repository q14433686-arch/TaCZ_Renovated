package com.tacz.guns.resource.network;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import com.tacz.guns.GunMod;
import com.tacz.guns.api.modifier.JsonProperty;
import com.tacz.guns.resource.CommonAssetsManager;
import com.tacz.guns.resource.ICommonResourceProvider;
import com.tacz.guns.resource.filter.RecipeFilter;
import com.tacz.guns.resource.pojo.data.recipe.TableRecipe;
import com.tacz.guns.resource.index.CommonAmmoIndex;
import com.tacz.guns.resource.index.CommonAttachmentIndex;
import com.tacz.guns.resource.index.CommonAttachmentVariantIndex;
import com.tacz.guns.resource.index.CommonSlotAdapterIndex;
import com.tacz.guns.resource.pojo.AttachmentVariantIndexPOJO;
import com.tacz.guns.resource.pojo.SlotAdapterIndexPOJO;
import com.tacz.guns.resource.pojo.data.attachment.SlotAdapterData;
import com.tacz.guns.resource.pojo.data.attachment.VariantData;
import com.tacz.guns.resource.index.CommonBlockIndex;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.manager.GunDataManager;
import com.tacz.guns.resource.modifier.AttachmentPropertyManager;
import com.tacz.guns.resource.pojo.GunIndexPOJO;
import com.tacz.guns.resource.pojo.data.attachment.AttachmentData;
import com.tacz.guns.resource.pojo.data.block.BlockData;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import com.tacz.guns.util.AllowAttachmentTagMatcher;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Nullable;
import org.luaj.vm2.LuaTable;

import java.util.*;

/**
 * 网络位置的缓存<br/>
 * 用于存储从网络获取的数据
 */
public enum CommonNetworkCache implements ICommonResourceProvider {
    INSTANCE;

    public Map<Identifier, GunData> gunData = new HashMap<>();
    public Map<Identifier, AttachmentData> attachmentData = new HashMap<>();
    public Map<Identifier, RecipeFilter> recipeFilter = new HashMap<>();
    /** 第 12 轮：服务端同步过来的工作台配方（26.2 客户端无完整配方表）。 */
    public Map<Identifier, TableRecipe> tableRecipe = new HashMap<>();
    public Map<Identifier, BlockData> blockData = new HashMap<>();
    public Map<Identifier, CommonGunIndex> gunIndex = new HashMap<>();
    public Map<Identifier, CommonAmmoIndex> ammoIndex = new HashMap<>();
    public Map<Identifier, CommonAttachmentIndex> attachmentIndex = new HashMap<>();
    public Map<Identifier, CommonBlockIndex> blockIndex = new HashMap<>();
    /** Extended 1.2 resources; only a v2 sync may populate them. */
    public final Map<Identifier, VariantData> attachmentVariantData = new HashMap<>();
    public final Map<Identifier, CommonAttachmentVariantIndex> attachmentVariantIndex = new HashMap<>();
    public final Map<Identifier, SlotAdapterData> slotAdapterData = new HashMap<>();
    public final Map<Identifier, CommonSlotAdapterIndex> slotAdapterIndex = new HashMap<>();
    public Map<Identifier, Set<String>> attachmentTags = new HashMap<>();
    public Map<Identifier, Set<String>> allowAttachmentTags = new HashMap<>();

    @Nullable
    @Override
    public GunData getGunData(Identifier id) {
        return gunData.get(id);
    }

    @Nullable
    @Override
    public AttachmentData getAttachmentData(Identifier attachmentId) {
        return attachmentData.get(attachmentId);
    }

    @Nullable
    @Override
    public BlockData getBlockData(Identifier id) {
        return blockData.get(id);
    }

    @Nullable
    @Override
    public TableRecipe getTableRecipe(Identifier recipeId) {
        return tableRecipe.get(recipeId);
    }

    @Override
    public java.util.Set<Map.Entry<Identifier, TableRecipe>> getAllTableRecipes() {
        return tableRecipe.entrySet();
    }

    public RecipeFilter getRecipeFilter(Identifier id) {
        return recipeFilter.get(id);
    }

    @Nullable
    @Override
    public CommonGunIndex getGunIndex(Identifier id) {
        return gunIndex.get(id);
    }

    @Override
    public @Nullable CommonAmmoIndex getAmmoIndex(Identifier ammoId) {
        return ammoIndex.get(ammoId);
    }

    @Override
    public @Nullable CommonAttachmentIndex getAttachmentIndex(Identifier attachmentId) {
        return attachmentIndex.get(attachmentId);
    }

    @Override
    public @Nullable CommonBlockIndex getBlockIndex(Identifier blockId) {
        return blockIndex.get(blockId);
    }

    @Override
    public @Nullable VariantData getAttachmentVariantData(Identifier id) {
        return attachmentVariantData.get(id);
    }

    @Override
    public @Nullable CommonAttachmentVariantIndex getAttachmentVariantIndex(Identifier id) {
        return attachmentVariantIndex.get(id);
    }

    @Override
    public Set<Map.Entry<Identifier, CommonAttachmentVariantIndex>> getAllAttachmentVariants() {
        return attachmentVariantIndex.entrySet();
    }

    @Override
    public @Nullable SlotAdapterData getSlotAdapterData(Identifier id) {
        return slotAdapterData.get(id);
    }

    @Override
    public @Nullable CommonSlotAdapterIndex getSlotAdapterIndex(Identifier id) {
        return slotAdapterIndex.get(id);
    }

    @Override
    public Set<Map.Entry<Identifier, CommonSlotAdapterIndex>> getAllSlotAdapters() {
        return slotAdapterIndex.entrySet();
    }

    @Override
    public @Nullable LuaTable getScript(Identifier scriptId) {
        return null; // 脚本不需要同步
    }

    @Override
    public Set<Map.Entry<Identifier, CommonGunIndex>> getAllGuns() {
        return gunIndex.entrySet();
    }

    @Override
    public Set<Map.Entry<Identifier, CommonAmmoIndex>> getAllAmmos() {
        return ammoIndex.entrySet();
    }

    @Override
    public Set<Map.Entry<Identifier, CommonAttachmentIndex>> getAllAttachments() {
        return attachmentIndex.entrySet();
    }

    @Override
    public Set<Map.Entry<Identifier, CommonBlockIndex>> getAllBlocks() {
        return blockIndex.entrySet();
    }

    @Override
    public Set<String> getAttachmentTags(Identifier registryName) {
        return attachmentTags.get(registryName);
    }

    @Override
    public Set<String> getAllowAttachmentTags(Identifier registryName) {
        return allowAttachmentTags.get(registryName);
    }

    public void clear() {
        gunData.clear();
        attachmentData.clear();
        gunIndex.clear();
        ammoIndex.clear();
        attachmentIndex.clear();
        blockIndex.clear();
        recipeFilter.clear();
        tableRecipe.clear();
        blockData.clear();
        attachmentVariantData.clear();
        attachmentVariantIndex.clear();
        slotAdapterData.clear();
        slotAdapterIndex.clear();

        attachmentTags.clear();
        allowAttachmentTags.clear();
        AllowAttachmentTagMatcher.resetCache();
    }

    public void fromNetwork(Map<DataType, Map<Identifier, String>> cache) {
        clear();
        // 延后处理
        Map<DataType, Map<Identifier, String>> delayed = new HashMap<>();
        for (Map.Entry<DataType, Map<Identifier, String>> entry : cache.entrySet()) {
            switch (entry.getKey()) {
                case GUN_INDEX:
                case AMMO_INDEX:
                case ATTACHMENT_INDEX:
                case BLOCK_INDEX:
                case ATTACHMENT_VARIANT_INDEX:
                case SLOT_ADAPTER_INDEX:
                    delayed.put(entry.getKey(), entry.getValue());
                    break;
                default:
                    fromNetwork(entry.getKey(), entry.getValue());
            }
        }
        for (Map.Entry<DataType, Map<Identifier, String>> entry : delayed.entrySet()) {
            fromNetwork(entry.getKey(), entry.getValue());
        }
    }

    private <T> T parse(String json, Class<T> dataClass) {
        return CommonAssetsManager.GSON.fromJson(json, dataClass);
    }

    private AttachmentData parseAttachmentData(String json) {
        AttachmentData data = CommonAssetsManager.GSON.fromJson(json, AttachmentData.class);
        JsonElement element = CommonAssetsManager.GSON.fromJson(json, JsonElement.class);
        if (data != null) {
            // 序列化注册的配件属性修改
            AttachmentPropertyManager.getModifiers().forEach((key, value) -> {
                if (!element.isJsonObject()) {
                    return;
                }
                JsonObject jsonObject = element.getAsJsonObject();
                if (value.hasJsonField(jsonObject)) {
                    JsonProperty<?> property = value.readJson(json);
                    property.initComponents();
                    data.addModifier(key, property);
                }
            });
        }
        return data;
    }

    private void resolveAttachmentTags(Map<Identifier, String> data) {
        for (Map.Entry<Identifier, String> entry : data.entrySet()) {
            List<String> tags = CommonAssetsManager.GSON.fromJson(entry.getValue(), new TypeToken<>() {
            });
            if (entry.getKey().getPath().startsWith("allow_attachments/") && entry.getKey().getPath().length() > 18) {
                Identifier gunId = entry.getKey().withPath(entry.getKey().getPath().substring(18));
                allowAttachmentTags.computeIfAbsent(gunId, (v) -> new HashSet<>()).addAll(tags);
            } else {
                attachmentTags.computeIfAbsent(entry.getKey(), (v) -> new HashSet<>()).addAll(tags);
            }
        }
    }


    private void fromNetwork(DataType type, Map<Identifier, String> data) {
        for (Map.Entry<Identifier, String> entry : data.entrySet()) {
            try {
                switch (type) {
                    case GUN_DATA -> gunData.put(entry.getKey(), GunDataManager.parseData(JsonParser.parseString(entry.getValue())));
                    // Decode against this cache even in singleplayer, where the integrated
                    // server's CommonAssetsManager also exists in the same JVM.
                    case GUN_INDEX -> gunIndex.put(entry.getKey(), CommonGunIndex.getInstance(
                            parse(entry.getValue(), GunIndexPOJO.class), this));
                    case AMMO_INDEX -> ammoIndex.put(entry.getKey(), parse(entry.getValue(), CommonAmmoIndex.class));
                    case ATTACHMENT_DATA -> attachmentData.put(entry.getKey(), parseAttachmentData(entry.getValue()));
                    case ATTACHMENT_INDEX ->
                            attachmentIndex.put(entry.getKey(), parse(entry.getValue(), CommonAttachmentIndex.class));
                    case ATTACHMENT_TAGS -> resolveAttachmentTags(data);
                    case BLOCK_INDEX -> blockIndex.put(entry.getKey(), parse(entry.getValue(), CommonBlockIndex.class));
                    case RECIPE_FILTER -> recipeFilter.put(entry.getKey(), parse(entry.getValue(), RecipeFilter.class));
                    // Validate again for servers that still sync rejected/raw recipes.
                    case RECIPES -> {
                        TableRecipe recipe = parse(entry.getValue(), TableRecipe.class);
                        String error = TableRecipe.validationError(recipe);
                        if (error != null) {
                            throw new JsonParseException(error);
                        }
                        tableRecipe.put(entry.getKey(), recipe);
                    }
                    case BLOCK_DATA -> blockData.put(entry.getKey(), parse(entry.getValue(), BlockData.class));
                    case ATTACHMENT_VARIANT_DATA ->
                            attachmentVariantData.put(entry.getKey(), parse(entry.getValue(), VariantData.class));
                    case ATTACHMENT_VARIANT_INDEX -> attachmentVariantIndex.put(entry.getKey(),
                            CommonAttachmentVariantIndex.getInstance(
                                    parse(entry.getValue(), AttachmentVariantIndexPOJO.class), this));
                    case SLOT_ADAPTER_DATA ->
                            slotAdapterData.put(entry.getKey(), parse(entry.getValue(), SlotAdapterData.class));
                    case SLOT_ADAPTER_INDEX -> slotAdapterIndex.put(entry.getKey(),
                            CommonSlotAdapterIndex.getInstance(
                                    parse(entry.getValue(), SlotAdapterIndexPOJO.class), this));
                }
            } catch (IllegalArgumentException | JsonParseException exception) {
                // A v2 pack is applied as a whole: dropping one variant or adapter would leave the
                // client rendering a gun the server does not agree with, so the caller disconnects
                // instead. Legacy types keep the tolerant path (a broken optional file is skipped).
                if (type.needsExtendedSchema()) {
                    throw new JsonParseException("Failed to parse extended data " + type + " with id "
                            + entry.getKey(), exception);
                }
                GunMod.LOGGER.warn("Failed to parse data from network for {} with id {}", type, entry.getKey(), exception);
            }
        }
    }
}
