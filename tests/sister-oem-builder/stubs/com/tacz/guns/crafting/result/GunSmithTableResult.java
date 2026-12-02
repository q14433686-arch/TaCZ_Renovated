package com.tacz.guns.crafting.result;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
public final class GunSmithTableResult {
 public static final String GUN="gun", AMMO="ammo", ATTACHMENT="attachment";
 private final ItemStack result;
 public GunSmithTableResult(ItemStack result, Identifier group) { this.result=result; }
 public ItemStack getResult() { return result; }
}
