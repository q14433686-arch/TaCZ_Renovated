package com.tacz.guns.api.item;
import net.minecraft.resources.Identifier; import net.minecraft.world.item.ItemStack; import net.minecraft.world.entity.LivingEntity; import com.tacz.guns.api.item.gun.FireMode;
public interface IGun {
 Identifier getGunId(ItemStack item); FireMode getFireMode(ItemStack item); boolean hasBulletInBarrel(ItemStack item);
 boolean useInventoryAmmo(ItemStack item); boolean hasInventoryAmmo(LivingEntity e,ItemStack item,boolean check);
 int getCurrentAmmoCount(ItemStack item); boolean isOverheatLocked(ItemStack item);
 void reduceCurrentAmmoCount(ItemStack item); void setBulletInBarrel(ItemStack item,boolean value);
}
