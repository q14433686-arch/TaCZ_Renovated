package com.tacz.guns.api.item.builder;

import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.gun.FireMode;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import java.util.EnumMap;

/** Frozen pre-OEM signatures, used only to compile an old addon fixture. */
public final class GunItemBuilder {
    public static GunItemBuilder create() { return null; }
    public GunItemBuilder setCount(int value) { return this; }
    public GunItemBuilder setAmmoCount(int value) { return this; }
    public GunItemBuilder setId(Identifier value) { return this; }
    public GunItemBuilder setFireMode(FireMode value) { return this; }
    public GunItemBuilder setAmmoInBarrel(boolean value) { return this; }
    public GunItemBuilder setHeatData(boolean value) { return this; }
    public GunItemBuilder putAttachment(AttachmentType type, Identifier id) { return this; }
    public GunItemBuilder putAllAttachment(EnumMap<AttachmentType, Identifier> values) { return this; }
    public ItemStack build() { return null; }
    public ItemStack forceBuild() { return null; }
}
