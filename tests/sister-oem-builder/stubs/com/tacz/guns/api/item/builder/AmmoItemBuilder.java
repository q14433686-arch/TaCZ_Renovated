package com.tacz.guns.api.item.builder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
public final class AmmoItemBuilder {
 public static AmmoItemBuilder create() { return new AmmoItemBuilder(); }
 public AmmoItemBuilder setCount(int count) { return this; }
 public AmmoItemBuilder setId(Identifier id) { return this; }
 public ItemStack build() { return ItemStack.EMPTY; }
}
