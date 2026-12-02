package com.tacz.guns.api.client.other;
import net.minecraft.world.item.ItemStack;
public class KeepingItemRenderer {
    public static final KeepingItemRenderer INSTANCE = new KeepingItemRenderer();
    public int clears;
    public static KeepingItemRenderer getRenderer() { return INSTANCE; }
    public void keep(ItemStack stack, long timeMs) { }
    public void clearKeptItem() { clears++; }
}
