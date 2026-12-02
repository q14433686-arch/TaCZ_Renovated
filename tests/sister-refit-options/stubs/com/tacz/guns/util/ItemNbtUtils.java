package com.tacz.guns.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

/** Data-component double: the custom tag lives on the stack instead of a DataComponents entry. */
public final class ItemNbtUtils {
    private ItemNbtUtils() {
    }

    public static CompoundTag getTag(ItemStack stack) {
        return stack.customTag().copy();
    }

    public static void updateTag(ItemStack stack, Consumer<CompoundTag> update) {
        CompoundTag tag = stack.customTag().copy();
        update.accept(tag);
        stack.setCustomTag(tag);
    }
}
