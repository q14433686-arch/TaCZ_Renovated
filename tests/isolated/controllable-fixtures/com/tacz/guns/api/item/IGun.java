package com.tacz.guns.api.item;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
public interface IGun {
    static boolean mainHandHoldGun(LocalPlayer player) { return getIGunOrNull(player.getMainHandItem()) != null; }
    static IGun getIGunOrNull(ItemStack stack) { return stack != null && stack.getItem() instanceof IGun gun ? gun : null; }
}
