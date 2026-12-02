package com.tacz.guns.resource.pojo.data.gun;
import com.google.gson.annotations.SerializedName; import com.tacz.guns.api.item.gun.FireMode;
import net.minecraft.resources.Identifier; import java.util.*;
public class GunData {
 @SerializedName("ammo") public Identifier ammoId=Identifier.fromNamespaceAndPath("fixture","ammo");
 @SerializedName("script") public Identifier script;
 @SerializedName("allow_ammo_unload") public boolean allow;
 @SerializedName("reload") public GunReloadData reload=new GunReloadData();
 public Map<InaccuracyType,Float> inaccuracy;
 public Identifier getAmmoId(){return ammoId;} public int getAmmoAmount(){return 30;}
 public int[] getExtendedMagAmmoAmount(){return null;} public int getRoundsPerMinute(){return 300;}
 public Bolt getBolt(){return Bolt.CLOSED_BOLT;} public GunReloadData getReloadData(){return reload;}
 public List<FireMode> getFireModeSet(){return Collections.singletonList(FireMode.SEMI);}
 public Map<InaccuracyType,Float> getInaccuracy(){return inaccuracy;} public void setInaccuracy(Map<InaccuracyType,Float> v){inaccuracy=v;}
 public GunRecoil getRecoil(){return new GunRecoil();} public Identifier getScript(){return script;}
 public Map<String,Object> getScriptParam(){return null;} public BulletData getBulletData(){return new BulletData();}
 public boolean isAllowAmmoUnload(){return allow;}
}
