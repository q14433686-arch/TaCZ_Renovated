package com.tacz.guns.resource.index;
import com.tacz.guns.resource.pojo.data.gun.GunData;
public final class CommonGunIndex {
    public final GunData data = new GunData();
    public GunData getGunData() { return data; }
    public String getType() { return "fixture:gun"; }
    public Pojo getPojo() { return new Pojo(); }
    public static final class Pojo { public String getItemType() { return "fixture:gun"; } }
}
