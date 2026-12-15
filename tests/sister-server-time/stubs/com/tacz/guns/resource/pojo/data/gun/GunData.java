package com.tacz.guns.resource.pojo.data.gun;
import com.tacz.guns.api.item.gun.FireMode; import net.minecraft.world.entity.LivingEntity; import net.minecraft.world.item.ItemStack;
public class GunData {
 public boolean forceReload, forceBolt;
 public Bolt bolt = Bolt.OPEN_BOLT;
 public boolean isForceAimExitOnReload(){return forceReload;} public boolean isForceAimExitOnBolt(){return forceBolt;}
 public boolean blocksAim(boolean reload, boolean bolting){return forceReload && reload || forceBolt && bolting;}
 public float getAimTime(){return .2f;} public float getSprintTime(){return .2f;}
 public ChargeData getChargeData(FireMode mode){return null;} public Bolt getBolt(){return bolt;}
 public boolean hasHeatData(){return false;} public long getShootInterval(LivingEntity e,FireMode f,ItemStack s){return 1000;}
 public Burst getBurstData(){return new Burst();} public static class Burst { public float getMinInterval(){return 1f;} }
}
