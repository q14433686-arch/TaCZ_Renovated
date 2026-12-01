package com.tacz.guns.util;

import net.minecraft.world.item.ItemStack;

/** Marker used for pack-provided virtual parts, which must never be returned as physical items. */
public final class VirtualOemAttachment {
    private static final String VIRTUAL_OEM_TAG = "VirtualOemAttachment";

    private VirtualOemAttachment() { }

    public static void mark(ItemStack stack) {
        if (!stack.isEmpty()) {
            ItemNbtUtils.updateTag(stack, tag -> tag.putBoolean(VIRTUAL_OEM_TAG, true));
        }
    }

    public static boolean isMarked(ItemStack stack) {
        return !stack.isEmpty() && ItemNbtUtils.getTag(stack).getBooleanOr(VIRTUAL_OEM_TAG, false);
    }
}
