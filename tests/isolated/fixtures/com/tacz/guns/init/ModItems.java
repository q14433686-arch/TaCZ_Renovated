package com.tacz.guns.init;
import com.tacz.guns.api.item.IAmmoBox;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
public class ModItems {
 public static final Holder<Box> AMMO_BOX=new Holder<>(new Box());
 public static final Holder<Item> MODERN_KINETIC_GUN=new Holder<>(new Item(1));
 public record Holder<T>(T value) {public T get(){return value;}}
 public static class Box extends Item implements IAmmoBox {
  public Box(){super(1);} public Identifier getAmmoId(ItemStack s){return s.ammoId;}
  public void setAmmoId(ItemStack s,Identifier id){s.ammoId=id;} public int getAmmoCount(ItemStack s){return s.all||s.creative?Integer.MAX_VALUE:s.boxAmmo;}
  public void setAmmoCount(ItemStack s,int n){s.boxAmmo=n;} public boolean isAmmoBoxOfGun(ItemStack gun,ItemStack s){return s.all;}
  public ItemStack setAmmoLevel(ItemStack s,int n){s.boxLevel=n;return s;} public int getAmmoLevel(ItemStack s){return s.boxLevel;}
  public boolean isCreative(ItemStack s){return s.creative;} public boolean isAllTypeCreative(ItemStack s){return s.all;}
  public ItemStack setCreative(ItemStack s,boolean all){s.all=all;s.creative=!all;return s;}
 }
}
