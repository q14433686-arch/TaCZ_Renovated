package com.tacz.guns.api.event.common; import com.tacz.guns.api.LogicalSide; import net.minecraft.world.entity.LivingEntity; import net.minecraft.world.item.ItemStack;
public class GunFireEvent { public GunFireEvent(LivingEntity e,ItemStack i,LogicalSide s){} public boolean isCanceled(){return false;} }
