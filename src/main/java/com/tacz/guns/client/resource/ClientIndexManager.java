package com.tacz.guns.client.resource;

import com.google.common.collect.Maps;
import com.tacz.guns.GunMod;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAttachment;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.client.resource.index.ClientAmmoIndex;
import com.tacz.guns.client.resource.index.ClientAttachmentIndex;
import com.tacz.guns.client.resource.index.ClientAttachmentVariantIndex;
import com.tacz.guns.client.resource.index.ClientSlotAdapterIndex;
import com.tacz.guns.client.resource.index.ClientBlockIndex;
import com.tacz.guns.client.resource.index.ClientGunIndex;
import com.tacz.guns.resource.modifier.AttachmentPropertyManager;
import com.tacz.guns.resource.pojo.AmmoIndexPOJO;
import com.tacz.guns.resource.pojo.AttachmentVariantIndexPOJO;
import com.tacz.guns.resource.pojo.AttachmentIndexPOJO;
import com.tacz.guns.resource.pojo.BlockIndexPOJO;
import com.tacz.guns.resource.pojo.GunIndexPOJO;
import com.tacz.guns.resource.pojo.SlotAdapterIndexPOJO;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.Set;

public class ClientIndexManager {
    private static final int HOTBAR_SLOT_COUNT = 9;
    private static final Set<Identifier> WARNED_MISSING_GUN_DISPLAYS = java.util.concurrent.ConcurrentHashMap.newKeySet();

    public static final Map<Identifier, GunDisplayInstance> GUN_DISPLAY = Maps.newHashMap();
    public static final Map<Identifier, ClientGunIndex> GUN_INDEX = Maps.newHashMap();
    public static final Map<Identifier, ClientAmmoIndex> AMMO_INDEX = Maps.newHashMap();
    public static final Map<Identifier, ClientAttachmentIndex> ATTACHMENT_INDEX = Maps.newHashMap();
    public static final Map<Identifier, ClientBlockIndex> BLOCK_INDEX = Maps.newHashMap();
    /** Extended 1.2 options; empty unless a negotiated v2 sync populated the common indexes. */
    public static final Map<Identifier, ClientAttachmentVariantIndex> ATTACHMENT_VARIANT_INDEX = Maps.newHashMap();
    public static final Map<Identifier, ClientSlotAdapterIndex> SLOT_ADAPTER_INDEX = Maps.newHashMap();

    /**
     * 资产代次令牌：异步烘焙线程只认这个计数器，绝不直接读渲染线程的 HashMap，
     * 因此重载后迟到的旧任务无法被选中。
     */
    private static volatile long revision;
    static long revision() { return revision; }

    public static void clear() {
        GUN_DISPLAY.values().forEach(GunDisplayInstance::retireModels);
        ++revision;
        GUN_DISPLAY.clear();
        GUN_INDEX.clear();
        AMMO_INDEX.clear();
        ATTACHMENT_INDEX.clear();
        BLOCK_INDEX.clear();
        ATTACHMENT_VARIANT_INDEX.clear();
        SLOT_ADAPTER_INDEX.clear();
        WARNED_MISSING_GUN_DISPLAYS.clear();
    }

    public static void reload() {
        clear();
        loadGunDisplay();
        loadGunIndex();
        loadAmmoIndex();
        loadAttachmentIndex();
        loadBlockIndex();
        loadRefitOptionIndexes();
        GunMod.LOGGER.info("WP④ client gun pack loaded: displays={} guns={} ammo={} attachments={} blocks={} variants={} adapters={} recipes={}",
                GUN_DISPLAY.size(), GUN_INDEX.size(), AMMO_INDEX.size(), ATTACHMENT_INDEX.size(), BLOCK_INDEX.size(),
                ATTACHMENT_VARIANT_INDEX.size(), SLOT_ADAPTER_INDEX.size(),
                com.tacz.guns.resource.CommonAssetsManager.get().getAllTableRecipes().size());
        warmUpInventoryModels();

        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null && IGun.mainHandHoldGun(player)) {
            AttachmentPropertyManager.postChangeEvent(player, player.getMainHandItem());

            // 自动切一次枪，以便刷新状态机
            IClientPlayerGunOperator.fromLocalPlayer(player).draw(ItemStack.EMPTY);
            // 26.2 已解决: FirstPersonRenderHandler.reset() 的功能已由
            // AnimateGeoItemRenderer.needReInit()/tryInit() 自动重初始化机制取代。
        }
    }

    public static void loadGunIndex() {
        TimelessAPI.getAllCommonGunIndex().forEach(index -> {
            Identifier id = index.getKey();
            GunIndexPOJO pojo = index.getValue().getPojo();
            try {
                GUN_INDEX.put(id, ClientGunIndex.getInstance(pojo));
            } catch (IllegalArgumentException exception) {
                GunMod.LOGGER.warn("{} index file read fail!", id, exception);
            }
        });
    }

    public static void loadGunDisplay() {
        ClientAssetsManager.INSTANCE.getGunDisplays().forEach(entry -> {
            Identifier displayId = entry.getKey();
            try {
                GUN_DISPLAY.put(displayId, GunDisplayInstance.create(displayId, entry.getValue()));
            } catch (IllegalArgumentException exception) {
                GunMod.LOGGER.warn("{} display file read fail!", displayId, exception);
            }
        });
    }

    public static GunDisplayInstance getOrCreateGunDisplay(Identifier displayId) {
        if (displayId == null) return null;
        GunDisplayInstance instance = GUN_DISPLAY.get(displayId);
        if (instance != null) {
            return instance;
        }
        if (WARNED_MISSING_GUN_DISPLAYS.add(displayId)) {
            GunMod.LOGGER.warn("Gun display {} is unavailable (assets/{}/display/guns/{}.json)",
                    displayId, displayId.getNamespace(), displayId.getPath());
        }
        return null;
    }

    public static void loadAmmoIndex() {
        TimelessAPI.getAllCommonAmmoIndex().forEach(index -> {
            Identifier id = index.getKey();
            AmmoIndexPOJO pojo = index.getValue().getPojo();
            try {
                AMMO_INDEX.put(id, ClientAmmoIndex.getInstance(pojo));
            } catch (IllegalArgumentException exception) {
                GunMod.LOGGER.warn("{} index file read fail!", id, exception);
            }
        });
    }

    public static void loadAttachmentIndex() {
        TimelessAPI.getAllCommonAttachmentIndex().forEach(index -> {
            Identifier id = index.getKey();
            AttachmentIndexPOJO pojo = index.getValue().getPojo();
            try {
                ATTACHMENT_INDEX.put(id, ClientAttachmentIndex.getInstance(id, pojo));
            } catch (IllegalArgumentException exception) {
                GunMod.LOGGER.warn("{} index file read fail!", id, exception);
            }
        });
    }

    public static void loadBlockIndex() {
        TimelessAPI.getAllCommonBlockIndex().forEach(index -> {
            Identifier id = index.getKey();
            BlockIndexPOJO pojo = index.getValue().getPojo();
            try {
                BLOCK_INDEX.put(id, ClientBlockIndex.getInstance(pojo));
            } catch (IllegalArgumentException exception) {
                GunMod.LOGGER.warn("{} index file read fail!", id, exception);
            }
        });
    }

    /**
     * Builds the client-side variant/adapter options. Both are strictly optional: a v1 server
     * simply yields empty maps, and one malformed option is logged and skipped rather than
     * aborting the whole reload.
     */
    public static void loadRefitOptionIndexes() {
        TimelessAPI.getAllCommonAttachmentVariantIndex().forEach(index -> {
            Identifier id = index.getKey();
            AttachmentVariantIndexPOJO pojo = index.getValue().getPojo();
            try {
                ATTACHMENT_VARIANT_INDEX.put(id, new ClientAttachmentVariantIndex(pojo));
            } catch (IllegalArgumentException exception) {
                GunMod.LOGGER.warn("{} attachment variant index file read fail!", id, exception);
            }
        });
        TimelessAPI.getAllCommonSlotAdapterIndex().forEach(index -> {
            Identifier id = index.getKey();
            SlotAdapterIndexPOJO pojo = index.getValue().getPojo();
            try {
                SLOT_ADAPTER_INDEX.put(id, new ClientSlotAdapterIndex(pojo));
            } catch (IllegalArgumentException exception) {
                GunMod.LOGGER.warn("{} slot adapter index file read fail!", id, exception);
            }
        });
    }

    public static Set<Map.Entry<Identifier, ClientGunIndex>> getAllGuns() {
        return GUN_INDEX.entrySet();
    }

    public static Set<Map.Entry<Identifier, ClientAmmoIndex>> getAllAmmo() {
        return AMMO_INDEX.entrySet();
    }

    public static Set<Map.Entry<Identifier, ClientAttachmentIndex>> getAllAttachments() {
        return ATTACHMENT_INDEX.entrySet();
    }

    public static Set<Map.Entry<Identifier, ClientBlockIndex>> getAllBlocks() {
        return BLOCK_INDEX.entrySet();
    }

    public static void warmUpInventoryModels() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        warmUpItemForUse(player.getMainHandItem());
        warmUpItemForUse(player.getOffhandItem());
        warmUpHotbarModels(player);
        warmUpBackpackModels(player);
    }

    public static void warmUpEquippedAndHotbarModels() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        warmUpItemForUse(player.getMainHandItem());
        warmUpItemForUse(player.getOffhandItem());
        warmUpHotbarModels(player);
    }

    public static void warmUpBackpackModels() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        warmUpBackpackModels(player);
    }

    private static void warmUpHotbarModels(LocalPlayer player) {
        var items = player.getInventory().getNonEquipmentItems();
        int hotbarSize = Math.min(HOTBAR_SLOT_COUNT, items.size());
        for (int i = 0; i < hotbarSize; i++) {
            warmUpItemModel(items.get(i));
        }
    }

    private static void warmUpBackpackModels(LocalPlayer player) {
        var items = player.getInventory().getNonEquipmentItems();
        for (int i = Math.min(HOTBAR_SLOT_COUNT, items.size()); i < items.size(); i++) {
            warmUpItemModel(items.get(i));
        }
    }

    public static void warmUpItem(ItemStack stack) {
        warmUpItemForUse(stack);
    }

    public static void warmUpItemModel(ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        if (stack.getItem() instanceof IGun) {
            TimelessAPI.getGunDisplay(stack).ifPresent(display -> {
                display.warmUpLod();
                display.warmUpModel();
                display.warmUpRuntime();
            });
            return;
        }
        IAttachment attachment = IAttachment.getIAttachmentOrNull(stack);
        if (attachment != null) {
            TimelessAPI.getClientAttachmentIndex(attachment.getAttachmentId(stack)).ifPresent(ClientAttachmentIndex::warmUp);
            // The selected variant replaces the base model, so it must be ready before first use.
            TimelessAPI.getClientAttachmentVariantIndex(stack).ifPresent(ClientAttachmentVariantIndex::warmUp);
            return;
        }
        IAmmo ammo = IAmmo.getIAmmoOrNull(stack);
        if (ammo != null) {
            TimelessAPI.getClientAmmoIndex(ammo.getAmmoId(stack)).ifPresent(ClientAmmoIndex::warmUp);
        }
    }

    public static void warmUpItemForUse(ItemStack stack) {
        if (stack.isEmpty()) {
            return;
        }
        if (stack.getItem() instanceof IGun) {
            TimelessAPI.getGunDisplay(stack).ifPresent(display -> {
                display.warmUpLod();
                display.warmUpModel();
                display.warmUpRuntime();
            });
            return;
        }
        warmUpItemModel(stack);
    }
}
