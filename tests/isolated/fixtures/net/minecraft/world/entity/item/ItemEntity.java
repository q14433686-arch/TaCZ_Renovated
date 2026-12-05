package net.minecraft.world.entity.item;
import net.minecraft.server.level.ServerLevel; import net.minecraft.world.item.ItemStack;
public class ItemEntity {public final ItemStack stack; public int delay;
 public ItemEntity(ServerLevel l,double x,double y,double z,ItemStack s){stack=s;} public void setPickUpDelay(int n){delay=n;} public void setDefaultPickUpDelay(){delay=10;}
 public Vec getDeltaMovement(){return new Vec();} public void setDeltaMovement(Vec v){} public static class Vec{public Vec multiply(double x,double y,double z){return this;}} }
