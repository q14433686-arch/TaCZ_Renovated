package com.tacz.guns.api.item;
import net.minecraft.world.item.ItemStack;
public interface IAmmoBox {
    boolean isAmmoBoxOfGun(ItemStack gun, ItemStack box);
    boolean isAllTypeCreative(ItemStack box);
    boolean isCreative(ItemStack box);
    int getAmmoCount(ItemStack box);
    void setAmmoCount(ItemStack box, int count);
    void setAmmoId(ItemStack box, net.minecraft.resources.Identifier id);
    default net.minecraft.resources.Identifier getAmmoId(ItemStack box) { return new net.minecraft.resources.Identifier("fixture:ammo"); }
    default int getAmmoLevel(ItemStack box) { return 0; }
}
