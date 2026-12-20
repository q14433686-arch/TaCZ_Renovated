package com.tacz.guns.resource.pojo.data.gun; import net.minecraft.resources.Identifier; import net.minecraft.world.entity.LivingEntity; import net.minecraft.world.item.ItemStack; import com.tacz.guns.api.item.gun.FireMode;
public class GunData { public int max=5; public Bolt bolt=Bolt.CLOSED_BOLT; public GunReloadData reload=new GunReloadData(); public GunHeatData heat; public float boltTime,boltFeedTime;
 public float getDrawTime(){return 0;} public float getPutAwayTime(){return 0;} public Bolt getBolt(){return bolt;} public GunReloadData getReloadData(){return reload;} public Identifier getAmmoId(){return Identifier.parse("tacz:test");}
 public GunHeatData getHeatData(){return heat;} public boolean hasHeatData(){return heat!=null;} public ChargeData getChargeData(FireMode f){return null;}
 public BurstData getBurstData(){return new BurstData();} public long getBurstShootInterval(){return 1;} public long getShootInterval(LivingEntity e,FireMode f,ItemStack s){return 100;}
 public GunMeleeData getMeleeData(){return new GunMeleeData();} public float getBoltActionTime(){return boltTime;} public float getBoltFeedTime(){return boltFeedTime;}
 public java.util.List<FireMode> getFireModeSet(){return java.util.List.of(FireMode.SEMI);}
}
