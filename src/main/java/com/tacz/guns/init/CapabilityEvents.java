package com.tacz.guns.init;

import com.tacz.guns.GunMod;
import com.tacz.guns.block.entity.AmmoStorageBlockEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/**
 * 方块实体能力注册。
 *
 * <p>26.2 适配：Fabric {@code SidedStorageBlockEntity#getItemStorage(side)} 自动暴露被
 * NeoForge 的显式 {@link RegisterCapabilitiesEvent} 取代；弹药库对任意侧面都提供同一
 * {@code ResourceHandler<ItemResource>}。</p>
 */
@EventBusSubscriber(modid = GunMod.MOD_ID)
public final class CapabilityEvents {
    private CapabilityEvents() {}

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.Item.BLOCK, AmmoStorageBlockEntity.TYPE,
                (storage, side) -> storage.getItemHandler(side));
    }
}
