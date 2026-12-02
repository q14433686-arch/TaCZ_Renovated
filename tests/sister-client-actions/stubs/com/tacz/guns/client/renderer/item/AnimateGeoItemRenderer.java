package com.tacz.guns.client.renderer.item;
import net.minecraft.world.item.ItemStack;
public class AnimateGeoItemRenderer<A,B> {
    public long putAwayTime;
    public boolean hasInitializedStateMachine(ItemStack stack) { return true; }
    public long getPutAwayTime(ItemStack stack) { return putAwayTime; }
    public void tryExit(ItemStack stack, long time) { }
}
