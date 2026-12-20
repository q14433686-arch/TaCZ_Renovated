package com.tacz.guns.resource.pojo.data.gun; public class GunReloadData { public boolean infinite; public FeedType type=FeedType.MAGAZINE; public boolean isInfinite(){return infinite;}
 public FeedType getType(){return type;} public GunReloadTime getFeed(){return new GunReloadTime();} public GunReloadTime getCooldown(){return new GunReloadTime();} }
