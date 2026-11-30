package com.tacz.guns.api.item.ammo;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
@FunctionalInterface
public interface AmmoSourceProvider { AmmoSource findAmmoSource(LivingEntity shooter, ItemStack gun); }
