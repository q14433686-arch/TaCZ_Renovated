package com.tacz.guns.init;

import com.tacz.guns.GunMod;
import com.tacz.guns.inventory.AmmoStorageMenu;
import com.tacz.guns.inventory.GunSmithTableMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModContainer {
    public static final DeferredRegister<MenuType<?>> CONTAINER_TYPE =
            DeferredRegister.create(Registries.MENU, GunMod.MOD_ID);

    public static final DeferredHolder<MenuType<?>, MenuType<GunSmithTableMenu>> GUN_SMITH_TABLE_MENU =
            CONTAINER_TYPE.register("gun_smith_table_menu", () -> GunSmithTableMenu.TYPE);
    // 弹药库菜单（姊妹用 Fabric ExtendedScreenHandlerType<AmmoStorageMenu, BlockPos>；NeoForge 用 IMenuTypeExtension，
    // BlockPos extra data 由工厂读取消费）。
    public static final DeferredHolder<MenuType<?>, MenuType<AmmoStorageMenu>> AMMO_STORAGE_MENU =
            CONTAINER_TYPE.register("ammo_storage_menu", () -> AmmoStorageMenu.TYPE);
}
