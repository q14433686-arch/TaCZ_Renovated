package com.tacz.guns.api.item.builder;
import net.minecraft.resources.Identifier; import net.minecraft.world.item.Item; import net.minecraft.world.item.ItemStack;
public class AmmoItemBuilder { public static final Item AMMO=new Item(); private int count=1;
 public static AmmoItemBuilder create(){return new AmmoItemBuilder();}
 public AmmoItemBuilder setId(Identifier id){return this;} public AmmoItemBuilder setCount(int count){this.count=count;return this;}
 public ItemStack build(){return new ItemStack(AMMO,count);} }
