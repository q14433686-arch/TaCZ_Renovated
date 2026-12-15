package com.tacz.guns.api; import java.util.Optional; import net.minecraft.resources.Identifier;
public class TimelessAPI { public static Optional<Index> getCommonGunIndex(Identifier id){return Optional.of(new Index());}
 public static class Index { public GunData getGunData(){return new GunData();} }
 public static class GunData { public Identifier getAmmoId(){return Identifier.parse("fixture:ammo");} } }
