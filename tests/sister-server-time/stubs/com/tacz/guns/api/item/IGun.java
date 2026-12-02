package com.tacz.guns.api.item;
import net.minecraft.resources.Identifier; import net.minecraft.world.item.ItemStack; import net.minecraft.world.entity.LivingEntity; import com.tacz.guns.api.item.gun.FireMode;
public interface IGun {
 static IGun getIGunOrNull(ItemStack stack) { return stack != null && stack.getItem() instanceof IGun gun ? gun : null; }
 default Identifier getAttachmentId(ItemStack stack, com.tacz.guns.api.item.attachment.AttachmentType type) { return null; }
 default net.minecraft.nbt.CompoundTag getAttachmentTag(ItemStack stack, com.tacz.guns.api.item.attachment.AttachmentType type) { return null; }
 default void setAttachmentTag(ItemStack stack, com.tacz.guns.api.item.attachment.AttachmentType type, net.minecraft.nbt.CompoundTag tag) { }
 Identifier getGunId(ItemStack item); FireMode getFireMode(ItemStack item); boolean hasBulletInBarrel(ItemStack item);
 boolean useInventoryAmmo(ItemStack item); boolean hasInventoryAmmo(LivingEntity e,ItemStack item,boolean check);
 int getCurrentAmmoCount(ItemStack item); boolean isOverheatLocked(ItemStack item);
 void reduceCurrentAmmoCount(ItemStack item); void setBulletInBarrel(ItemStack item,boolean value);
}
