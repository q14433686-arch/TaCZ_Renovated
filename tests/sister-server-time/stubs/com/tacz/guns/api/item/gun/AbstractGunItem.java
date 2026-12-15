package com.tacz.guns.api.item.gun;
import com.tacz.guns.api.item.IGun; import com.tacz.guns.entity.shooter.ShooterDataHolder; import net.minecraft.world.entity.LivingEntity; import net.minecraft.world.item.ItemStack; import java.util.function.Supplier;
public abstract class AbstractGunItem implements IGun {
 public abstract void shoot(ShooterDataHolder data, ItemStack item, Supplier<Float> pitch, Supplier<Float> yaw, LivingEntity shooter);
 public abstract boolean useDummyAmmo(ItemStack item); public abstract int findAndExtractDummyAmmo(ItemStack item,int count);
 public boolean canReload(LivingEntity shooter, ItemStack item) { return true; }
 public boolean startReload(ShooterDataHolder data, ItemStack item, LivingEntity shooter) { return true; }
 public void interruptReload(ShooterDataHolder data, ItemStack item, LivingEntity shooter) { }
 public com.tacz.guns.api.entity.ReloadState tickReload(ShooterDataHolder data, ItemStack item, LivingEntity shooter) { return new com.tacz.guns.api.entity.ReloadState(); }
 public boolean startBolt(ShooterDataHolder data, ItemStack item, LivingEntity shooter) { return true; }
 public boolean tickBolt(ShooterDataHolder data, ItemStack item, LivingEntity shooter) { return false; }
 public void unloadAmmo(ShooterDataHolder data, ItemStack item, LivingEntity shooter) { }
}
