package com.tacz.guns.api.item.builder;
import com.tacz.guns.api.item.gun.FireMode; import net.minecraft.resources.Identifier; import net.minecraft.world.item.ItemStack;
public class GunItemBuilder { public static int defaultRequests; public static GunItemBuilder create(){return new GunItemBuilder();} public GunItemBuilder setId(Identifier id){return this;}
 public GunItemBuilder withDefaultAttachments(){defaultRequests++;return this;} public GunItemBuilder setFireMode(FireMode mode){return this;} public GunItemBuilder setAmmoCount(int count){return this;}
 public GunItemBuilder setHeatData(boolean value){return this;} public GunItemBuilder setAmmoInBarrel(boolean value){return this;}
 public ItemStack build(){return ItemStack.EMPTY;} }
