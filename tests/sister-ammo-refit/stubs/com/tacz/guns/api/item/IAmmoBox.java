package com.tacz.guns.api.item; import net.minecraft.world.item.ItemStack; import net.minecraft.resources.Identifier;
public interface IAmmoBox { boolean isAmmoBoxOfGun(ItemStack gun,ItemStack box); boolean isCreative(ItemStack box); boolean isAllTypeCreative(ItemStack box);
 int getAmmoCount(ItemStack box); void setAmmoCount(ItemStack box,int count); void setAmmoId(ItemStack box,Identifier id);
 Identifier getAmmoId(ItemStack box); int getAmmoLevel(ItemStack box); }
