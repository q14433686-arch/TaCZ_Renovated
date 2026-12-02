package com.tacz.guns.resource.index;
import com.tacz.guns.resource.pojo.data.gun.GunData; public class CommonGunIndex {
 public final GunData data=new GunData(); public boolean unloadAllowed=true;
 public GunData getGunData(){return data;} public boolean canUnloadAmmo(){return unloadAllowed;}
}
