package com.tacz.guns.client.init;

import com.tacz.guns.GunMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/** 客户端方块着色注册（26.2：Fabric BlockColorRegistry 的 NeoForge 对应物）。 */
@EventBusSubscriber(modid = GunMod.MOD_ID, value = Dist.CLIENT)
public final class ModColorHandlers {
    private ModColorHandlers() {}

    @SubscribeEvent
    public static void registerBlockTintSources(RegisterColorHandlersEvent.BlockTintSources event) {
        GunPegboardColors.register(event);
    }
}
