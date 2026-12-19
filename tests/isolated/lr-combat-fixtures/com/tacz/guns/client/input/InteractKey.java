package com.tacz.guns.client.input;
import com.mojang.blaze3d.platform.InputConstants; import net.minecraft.client.KeyMapping;
public final class InteractKey {
 public static final KeyMapping INTERACT_KEY=new KeyMapping(InputConstants.Type.KEYBOARD.getOrCreate(44));
 public static boolean dispatching;
 public static boolean isDispatchingUse(){return dispatching;}
 public static boolean sharesBinding(KeyMapping mapping){return !mapping.isUnbound() && !INTERACT_KEY.isUnbound() && INTERACT_KEY.getKey().equals(mapping.getKey());}
}
