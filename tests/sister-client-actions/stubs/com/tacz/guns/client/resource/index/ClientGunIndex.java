package com.tacz.guns.client.resource.index;
import com.tacz.guns.resource.pojo.data.gun.GunData;
public record ClientGunIndex(GunData data) { public GunData getGunData() { return data; } }
