package com.tacz.guns.api;
import net.minecraft.resources.Identifier;
public class DefaultAssets {
    public static final Identifier EMPTY_AMMO_ID = new Identifier("tacz:empty");
    public static boolean isEmptyAttachmentId(Identifier id) { return id == null; }
}
