package com.tacz.guns.api.item;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.gun.FireMode;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
public interface IGun {
    void setGunId(ItemStack stack, Identifier id);
    void setFireMode(ItemStack stack, FireMode mode);
    void setCurrentAmmoCount(ItemStack stack, int count);
    void setBulletInBarrel(ItemStack stack, boolean chambered);
    void setHeatAmount(ItemStack stack, float heat);
    boolean allowAttachmentType(ItemStack gun, AttachmentType type);
    boolean allowAttachment(ItemStack gun, ItemStack part);
    ItemStack getAttachment(ItemStack gun, AttachmentType type);
    void installAttachment(ItemStack gun, ItemStack part);
}
