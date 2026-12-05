package com.tacz.guns.client.init;

import com.tacz.guns.GunMod;
import com.tacz.guns.client.gui.AmmoStorageScreen;
import com.tacz.guns.client.gui.GunSmithTableScreen;
import com.tacz.guns.inventory.AmmoStorageMenu;
import com.tacz.guns.inventory.GunSmithTableMenu;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = GunMod.MOD_ID, value = Dist.CLIENT)
public class ModContainerScreen {
    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        // 1.2.0：新增弹药库界面
        event.register(AmmoStorageMenu.TYPE, AmmoStorageScreen::new);
        event.register(GunSmithTableMenu.TYPE, GunSmithTableScreen::new);
    }
}
