package com.tacz.guns.util;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import java.util.function.Consumer;
public final class ItemNbtUtils {
    public static CompoundTag getTag(ItemStack stack) {
        CompoundTag tag = new CompoundTag(); tag.virtualOem = stack.virtualOem; return tag;
    }
    public static void updateTag(ItemStack stack, Consumer<CompoundTag> update) {
        CompoundTag tag = getTag(stack); update.accept(tag); stack.virtualOem = tag.virtualOem;
    }
}
