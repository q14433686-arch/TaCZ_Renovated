package com.tacz.guns.crafting.result;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.tacz.guns.GunMod;
import com.tacz.guns.compat.shim.util.forge.CraftingHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * A resolved gun-smith recipe result.
 *
 * <p>Gun, ammo and attachment results are deliberately kept as
 * {@link RawGunTableResult} until the common indexes have finished loading. Custom results are
 * kept as JSON for the same reason: constructing an {@link ItemStack} during resource reload can
 * happen before all registries/components are ready. {@link #init()} is idempotent and is called
 * by the client screen and the server menu immediately before the result is used.</p>
 */
public class GunSmithTableResult {
    private static final Identifier EMPTY_GROUP = Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "empty");
    public static final String GUN = "gun";
    public static final String AMMO = "ammo";
    public static final String ATTACHMENT = "attachment";
    public static final String CUSTOM = "custom";

    private ItemStack result;
    private Identifier group;
    @Nullable
    private final RawGunTableResult rawResult;
    @Nullable
    private final JsonElement customResult;
    @Nullable
    private final Identifier groupOverride;
    private boolean initialized;
    /**
     * 该结果在配方 JSON 里的原始写法。
     *
     * <p>工作台配方要经网络同步到客户端（以及 JEI/REI 重建）。自定义结果若只留下一个已解析的
     * {@link ItemStack}，同步一侧就必须把它重新编码成「物品 + 组件」，而这正是 26.2 里最容易
     * 丢组件（附魔、自定义名、枪械 NBT）的一步。保留原文后，编码直接回放原文，客户端解出来的
     * 结果与服务端逐字节一致。</p>
     */
    @Nullable
    private JsonObject sourceJson;

    /** 记录配方 JSON 原文，供 {@link #encodeSpec()} 原样回放。 */
    public void setSourceJson(JsonObject spec) {
        this.sourceJson = spec == null ? null : spec.deepCopy();
    }

    /**
     * 该配方的稳定 id：优先用原文声明的 {@code id}，否则回退到空的 tacz id。
     * 用于 codec 解码时还原 {@link net.minecraft.resources.ResourceKey}。
     */
    public Identifier fallbackRecipeId() {
        JsonElement id = sourceJson == null ? null : sourceJson.get("id");
        if (id != null && id.isJsonPrimitive()) {
            try {
                return Identifier.parse(id.getAsString());
            } catch (RuntimeException ignored) {
                // 坏 id 不阻断解码，退回空 id。
            }
        }
        return EMPTY_GROUP;
    }

    /**
     * 把结果编码回配方 JSON。有原文就原样回放（保留自定义物品的组件与 NBT），
     * 否则退化为「custom + 已解析物品」的最小形式。
     */
    public JsonElement encodeSpec() {
        if (sourceJson != null) {
            return sourceJson.deepCopy();
        }
        com.google.gson.JsonObject obj = new com.google.gson.JsonObject();
        obj.addProperty("type", CUSTOM);
        obj.add("item", CraftingHelper.encodeItemStack(result));
        if (group != null) {
            obj.addProperty("group", group.toString());
        }
        return obj;
    }

    public GunSmithTableResult(ItemStack result, @Nullable Identifier group) {
        this.result = result == null ? ItemStack.EMPTY : result;
        this.group = group == null ? EMPTY_GROUP : group;
        this.rawResult = null;
        this.customResult = null;
        this.groupOverride = null;
        this.initialized = true;
    }

    public GunSmithTableResult(RawGunTableResult raw, @Nullable Identifier group) {
        this.result = ItemStack.EMPTY;
        this.group = group == null ? EMPTY_GROUP : group;
        this.rawResult = raw;
        this.customResult = null;
        this.groupOverride = group == null || EMPTY_GROUP.equals(group) ? null : group;
        this.initialized = false;
    }

    public GunSmithTableResult(JsonElement json, @Nullable Identifier group) {
        this.result = ItemStack.EMPTY;
        this.group = group == null ? EMPTY_GROUP : group;
        this.rawResult = null;
        this.customResult = json == null ? null : json.deepCopy();
        this.groupOverride = group;
        this.initialized = false;
    }

    /**
     * Resolves a deferred result once the common/client indexes are available.
     * Bad third-party custom results degrade to an empty result instead of breaking the entire
     * resource reload.
     */
    public synchronized void init() {
        if (initialized) {
            return;
        }
        try {
            if (rawResult != null) {
                GunSmithTableResult resolved = RawGunTableResult.init(rawResult);
                this.result = resolved.result;
                this.group = groupOverride == null ? resolved.group : groupOverride;
            } else if (customResult != null && customResult.isJsonObject()) {
                this.result = CraftingHelper.getItemStack(customResult.getAsJsonObject(), true);
            }
        } catch (RuntimeException exception) {
            GunMod.LOGGER.warn("Failed to resolve gun smith table result", exception);
            this.result = ItemStack.EMPTY;
            this.group = EMPTY_GROUP;
        } finally {
            this.initialized = true;
        }
    }

    public ItemStack getResult() {
        return result;
    }

    public Identifier getGroup() {
        return group;
    }
}
