package com.tacz.guns.api.item.ammo;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
/** Frozen two-method API used only to compile the legacy fixture. */
public interface AmmoSource {
    boolean hasAmmo(LivingEntity shooter, ItemStack gun);
    int consumeAmmo(LivingEntity shooter, ItemStack gun, int amount);
}
