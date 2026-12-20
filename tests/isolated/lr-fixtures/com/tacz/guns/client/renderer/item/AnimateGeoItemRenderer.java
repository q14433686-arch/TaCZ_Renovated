package com.tacz.guns.client.renderer.item;
import net.minecraft.world.item.ItemStack;
public class AnimateGeoItemRenderer<M,C> {
 public String lastTrigger;
 public void triggerAnimation(ItemStack stack,String trigger){lastTrigger=trigger;}
}
