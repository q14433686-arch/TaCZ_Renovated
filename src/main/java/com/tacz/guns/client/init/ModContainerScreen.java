package com.tacz.guns.client.init;

import com.tacz.guns.GunMod;
import com.tacz.guns.client.gui.AmmoStorageScreen;
import com.tacz.guns.client.gui.GunSmithTableScreen;
import com.tacz.guns.init.ModContainer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;

/**
 * 菜单 → 界面登记。NeoForge 26.4 移除了 {@code RegisterMenuScreensEvent}，
 * 改用 {@link DependentDeferredRegister.MenuScreen}。仅由 {@code GunModClient} 调用。
 */
public final class ModContainerScreen {
    private ModContainerScreen() {
    }

    public static void register(IEventBus modBus) {
        // 1.2.0：新增弹药库界面
        var screens = DependentDeferredRegister.createMenuScreens(GunMod.MOD_ID);
        screens.registerScreen(ModContainer.AMMO_STORAGE_MENU, AmmoStorageScreen::new);
        screens.registerScreen(ModContainer.GUN_SMITH_TABLE_MENU, GunSmithTableScreen::new);
        screens.register(modBus);
    }
}
