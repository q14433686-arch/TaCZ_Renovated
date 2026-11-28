package com.tacz.guns.api.item.gun;
import com.tacz.guns.api.item.IGun; import com.tacz.guns.entity.shooter.ShooterDataHolder; import net.minecraft.world.entity.LivingEntity; import net.minecraft.world.item.ItemStack; import java.util.function.Supplier;
public abstract class AbstractGunItem implements IGun {
 public abstract void shoot(ShooterDataHolder data, ItemStack item, Supplier<Float> pitch, Supplier<Float> yaw, LivingEntity shooter);
 public abstract boolean useDummyAmmo(ItemStack item); public abstract int findAndExtractDummyAmmo(ItemStack item,int count);
}
