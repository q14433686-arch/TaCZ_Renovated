package com.tacz.guns.resource.pojo.data.gun;
import com.tacz.guns.api.item.gun.FireMode; import net.minecraft.world.entity.LivingEntity; import net.minecraft.world.item.ItemStack;
public class GunData { public ChargeData getChargeData(FireMode mode){return null;} public Bolt getBolt(){return Bolt.OPEN_BOLT;}
 public boolean hasHeatData(){return false;} public long getShootInterval(LivingEntity e,FireMode f,ItemStack s){return 1000;}
 public Burst getBurstData(){return new Burst();} public static class Burst { public float getMinInterval(){return 1f;} } }
