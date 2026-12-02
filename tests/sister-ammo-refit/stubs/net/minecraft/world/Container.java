package net.minecraft.world;

import net.minecraft.world.item.ItemStack;

/** 26.2 的 {@code Container}：{@code VanillaContainerWrapper#of} 的入参。 */
public interface Container {
    int getContainerSize();

    ItemStack getItem(int slot);

    void setItem(int slot, ItemStack stack);

    void setChanged();
}
