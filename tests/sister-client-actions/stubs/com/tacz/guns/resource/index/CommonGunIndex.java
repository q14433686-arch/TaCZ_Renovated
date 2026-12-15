package com.tacz.guns.resource.index;
import com.tacz.guns.resource.pojo.data.gun.GunData;
public record CommonGunIndex(GunData data) {
 public GunData getGunData() { return data; }
 public boolean canUnloadAmmo() { return data.unloadAllowed; }
}
