package com.tacz.guns.api.item; import net.minecraft.world.item.ItemStack; import net.minecraft.resources.Identifier;
public interface IGun { Identifier getGunId(ItemStack s); float getHeatAmount(ItemStack s); void setHeatAmount(ItemStack s,float f); boolean isOverheatLocked(ItemStack s); void setOverheatLocked(ItemStack s,boolean b);
 static IGun getIGunOrNull(ItemStack s){return s != null && s.getItem() instanceof IGun g ? g : null;} }
