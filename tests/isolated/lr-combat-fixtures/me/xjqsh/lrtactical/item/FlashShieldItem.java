package me.xjqsh.lrtactical.item;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Compile-time substitute; actual shield geometry and durability are not implemented here. */
public class FlashShieldItem {
    public static Float tryBlock(LivingEntity entity, DamageSource source, float damage) { return null; }
    public static Float tryBlock(LivingEntity entity, ItemStack stack, DamageSource source, float damage) { return null; }
    public static void onBlocked(LivingEntity entity, ItemStack stack, DamageSource source,
                                 float blocked, float damage, int durability) {}
}
