package com.tacz.guns.compat.playeranimator;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import java.util.function.BiConsumer;
public final class PlayerAnimatorCompat {
 public static final Identifier ROTATION_ANIMATION = new Identifier("tacz", "rotation");
 public static boolean installed;
 public static boolean isInstalled(){return installed;}
 public static void init() {}
 public static void registerReloadListener(BiConsumer<Identifier,PreparableReloadListener> register) {}
}
