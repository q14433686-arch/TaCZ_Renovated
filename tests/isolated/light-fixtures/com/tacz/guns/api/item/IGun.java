package com.tacz.guns.api.item; import net.minecraft.world.item.ItemStack; import net.minecraft.resources.Identifier;
public interface IGun { static IGun getIGunOrNull(ItemStack s){return s.getItem() instanceof IGun g?g:null;} Identifier getGunId(ItemStack s); Identifier getGunDisplayId(ItemStack s); }
