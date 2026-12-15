package com.tacz.guns.api.item.ammo;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Loads a provider compiled separately against the pre-extension two-method API. */
public final class AmmoLegacyBinaryTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    public static void main(String[] args) throws ReflectiveOperationException {
        AmmoSourceProvider legacy = (AmmoSourceProvider) Class.forName("legacy.LegacyProvider")
                .getDeclaredConstructor().newInstance();
        AmmoSourceRegistry.register(legacy);
        Player player = new Player();
        ItemStack gun = new ItemStack(new Object());
        AmmoSource source = AmmoSourceRegistry.getAmmoSource(player, gun);
        check(AmmoSourceRegistry.hasAmmo(player, gun) && AmmoSourceRegistry.consumeAmmo(player, gun, 3) == 3,
                "old compiled provider methods still dispatch");
        check(source.getAvailableAmmoCount(player, gun).isEmpty()
                        && AmmoSourceRegistry.returnToCustomSource(player, gun, 3).orElseThrow() == 0,
                "new default methods execute for an old compiled source without AbstractMethodError");
        System.out.println("Previously compiled ammo-source API fixture passed against production interfaces");
    }
}
