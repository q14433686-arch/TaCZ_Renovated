package com.tacz.guns.resource.index; import com.tacz.guns.resource.pojo.data.gun.GunData;
public class CommonGunIndex { public final GunData data=new GunData(); public boolean unloadAllowed=true; public GunData getGunData(){return data;}
 public boolean canUnloadAmmo(){return unloadAllowed;}
 public int getSort(){return 0;} public String getType(){return "rifle";} public Pojo getPojo(){return new Pojo();}
 public static class Pojo { public String getName(){return "fixture";} }
}
