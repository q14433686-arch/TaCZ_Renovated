package com.tacz.guns.resource.pojo.data.gun;
import net.minecraft.resources.Identifier;
public class GunData {
 public int capacity=30;
 public Bolt bolt=Bolt.CLOSED_BOLT;
 public Reload reload=new Reload();
 public Identifier id=Identifier.parse("test:ammo");
 public Bolt getBolt(){return bolt;}
 public Reload getReloadData(){return reload;}
 public Identifier getAmmoId(){return id;}
 public static class Reload {
  public boolean infinite; public FeedType type=FeedType.MAGAZINE;
  public boolean isInfinite(){return infinite;} public FeedType getType(){return type;}
 }
}
