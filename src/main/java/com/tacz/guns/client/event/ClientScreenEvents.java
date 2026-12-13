package com.tacz.guns.client.event;

import com.tacz.guns.GunMod;
import com.tacz.guns.client.gui.ViewTuningScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * 屏幕初始化钩子（Fabric 的 {@code ScreenEvents.AFTER_INIT} 对应）。
 */
@EventBusSubscriber(modid = GunMod.MOD_ID, value = Dist.CLIENT)
public final class ClientScreenEvents {
    private ClientScreenEvents() {
    }

    @SubscribeEvent
    public static void onScreenInit(ScreenEvent.Init.Post event) {
        ViewTuningScreen.onScreenInit(event.getScreen());
    }
}
