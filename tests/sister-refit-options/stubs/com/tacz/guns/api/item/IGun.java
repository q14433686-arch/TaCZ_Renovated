package com.tacz.guns.api.item;

import com.tacz.guns.api.item.attachment.AttachmentType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Only the members the refit-option and slot-adapter code paths touch. */
public interface IGun {
    static IGun getIGunOrNull(ItemStack stack) {
        return stack != null && stack.getItem() instanceof IGun gun ? gun : null;
    }

    Identifier getGunId(ItemStack stack);

    ItemStack getAttachment(ItemStack gun, AttachmentType type);

    void installAttachment(ItemStack gun, ItemStack attachment);

    boolean allowAttachment(ItemStack gun, ItemStack attachment);

    boolean allowAttachmentType(ItemStack gun, AttachmentType type);

    default boolean hasAttachmentLock(ItemStack gun) {
        return false;
    }
}
