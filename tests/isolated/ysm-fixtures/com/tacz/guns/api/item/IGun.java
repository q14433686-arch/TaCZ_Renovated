package com.tacz.guns.api.item;
import com.tacz.guns.api.item.gun.FireMode;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
public interface IGun {
 Identifier getGunId(ItemStack stack);
 FireMode getFireMode(ItemStack stack);
 static IGun getIGunOrNull(ItemStack s){return s!=null && s.getItem() instanceof IGun gun ? gun : null;}
 static boolean mainHandHoldGun(LivingEntity e){return getIGunOrNull(e.getMainHandItem())!=null;}
 static FireMode getMainHandFireMode(LivingEntity e){IGun g=getIGunOrNull(e.getMainHandItem()); return g==null?FireMode.UNKNOWN:g.getFireMode(e.getMainHandItem());}
}
