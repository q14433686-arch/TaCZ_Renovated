package com.tacz.guns.api.item; import net.minecraft.world.item.ItemStack; import net.minecraft.resources.Identifier;
public interface IGun { Identifier getGunId(ItemStack stack); }
