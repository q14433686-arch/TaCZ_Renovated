package com.tacz.guns.init;

import com.tacz.guns.GunMod;
import com.tacz.guns.entity.sync.ModSyncedEntityData;
import com.tacz.guns.resource.GunPackLoader;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.item.Items;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;

/**
 * Mod-bus listeners are registered from {@link com.tacz.guns.GunMod} via {@code addListener}.
 * Evidence: AddPackFindersEvent implements IModBusEvent ②; EntityAttributeModificationEvent implements IModBusEvent ②.
 */
public final class CommonRegistry {
    private static boolean LOAD_COMPLETE = false;

    private CommonRegistry() {
    }

    public static void onSetupEvent(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ModSyncedEntityData.init();
            registerCauldronInteractions();
        });
    }

    /**
     * 对齐姊妹 {@code CommonRegistry#registerCauldronInteractions}（上游 1.21.1 @ 356bdf9）：炼药锅水洗掉两种挂板上的染色。
     * 1.21.11 仍按物品分发炼药锅交互、洗色 handler 是私有的，复用原版给皮革靴映射的同一个 handler ——
     * 它按 {@code #minecraft:dyeable}（已收录两种挂板）与 {@code DYED_COLOR} 判断，清除颜色、发统计并让水位下降。
     * 须在物品注册完成后调用（FMLCommonSetupEvent#enqueueWork）。
     */
    public static void registerCauldronInteractions() {
        var water = CauldronInteraction.WATER.map();
        CauldronInteraction wash = water.get(Items.LEATHER_BOOTS);
        if (wash == null) {
            GunMod.LOGGER.warn("[TaCZ] Vanilla leather-armour cauldron wash not found; pegboards cannot be washed");
            return;
        }
        water.put(ModItems.GUN_PEGBOARD.get(), wash);
        water.put(ModItems.GLOW_GUN_PEGBOARD.get(), wash);
    }

    public static void onLoadComplete(FMLLoadCompleteEvent event) {
        LOAD_COMPLETE = true;
    }

    public static boolean isLoadComplete() {
        return LOAD_COMPLETE;
    }

    public static void registerAttributes(EntityAttributeModificationEvent event) {
        event.getTypes().forEach(type -> event.add(type, ModAttributes.BULLET_RESISTANCE));
    }

    public static void onAddPackFinders(AddPackFindersEvent event) {
        // Capture the pack type at event-handling time (when we know the
        // correct type from the event) rather than setting a mutable field
        // on the singleton that can be overwritten by a later event firing
        // for the opposite PackType.  The lambda closes over the local
        // variable, so each repository gets the correct type.
        PackType type = event.getPackType();
        GunMod.LOGGER.info("WP③ onAddPackFinders called with packType={}", type);
        event.addRepositorySource(pOnLoad -> {
            GunMod.LOGGER.info("WP③ RepositorySource.loadPacks invoked for packType={}", type);
            GunPackLoader.INSTANCE.loadPacksForType(pOnLoad, type);
        });
    }
}
