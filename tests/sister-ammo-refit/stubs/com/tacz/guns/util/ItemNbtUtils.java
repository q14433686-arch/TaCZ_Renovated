package com.tacz.guns.util;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import java.util.function.Consumer;

/** Data-component double for the virtual OEM marker. */
public final class ItemNbtUtils {
    public static CompoundTag getTag(ItemStack stack) {
        CompoundTag result = new CompoundTag();
        result.virtualOem = stack.virtualOem;
        return result;
    }
    public static void updateTag(ItemStack stack, Consumer<CompoundTag> update) {
        CompoundTag tag = getTag(stack);
        update.accept(tag);
        stack.virtualOem = tag.virtualOem;
    }
}
