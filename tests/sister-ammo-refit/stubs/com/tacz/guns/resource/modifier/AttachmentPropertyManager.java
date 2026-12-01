package com.tacz.guns.resource.modifier;
import net.minecraft.world.entity.player.Player; import net.minecraft.world.item.ItemStack;
public class AttachmentPropertyManager { public static int changes; public static boolean fail;
 public static void postChangeEvent(Player player,ItemStack gun){changes++;if(fail)throw new IllegalStateException("addon event failed");} }
