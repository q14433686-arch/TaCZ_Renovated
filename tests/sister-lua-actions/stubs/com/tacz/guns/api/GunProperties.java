package com.tacz.guns.api;
import java.util.Map; import com.tacz.guns.resource.pojo.data.gun.InaccuracyType;
public class GunProperties {
 public static GunProperty<Map<InaccuracyType,Float>> INACCURACY=new GunProperty<>();
 public static GunProperty<Float> AMMO_SPEED=new GunProperty<>();
 public static Map<String,GunProperty<?>> all(){return Map.of();}
 public static class RuntimeOnly { public static final String MAX_HEAT="max_heat", SOUND_DISTANCE="sound_distance", BULLET_AMOUNT="bullet_amount", BURST_COUNT="burst_count", BURST_SHOOT_INTERVAL="burst_shoot_interval"; }
}
