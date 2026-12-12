package com.tacz.guns.compat.controllable;

import com.tacz.guns.api.item.gun.FireMode;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;

/** Client-only optional Controllable bridge; the integration is never loaded when the mod is absent. */
public final class ControllableCompat {
    private static final String MOD_ID = "controllable";

    private ControllableCompat() {}

    public static void init() {
        if (ModList.get().isLoaded(MOD_ID)) {
            ControllableInner.init();
        }
    }

    public static void onGunShoot(ItemStack gunItem, FireMode fireMode) {
        if (ModList.get().isLoaded(MOD_ID)) {
            ControllableInner.rumbleShoot(gunItem, fireMode);
        }
    }
}
