package com.tacz.guns.api.item;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** Only the held identifier boundary is modelled. */
public interface IGun {
    Identifier getGunId(ItemStack stack);
}
