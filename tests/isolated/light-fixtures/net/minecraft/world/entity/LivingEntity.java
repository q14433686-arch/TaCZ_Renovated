package net.minecraft.world.entity;
import net.minecraft.client.multiplayer.ClientLevel; import net.minecraft.world.item.*; import net.minecraft.world.phys.Vec3;
public class LivingEntity {
 public ClientLevel world; public Vec3 eye=Vec3.ZERO; public ItemStack hand=new ItemStack(new Item()); public int id=1;
 public ClientLevel level(){return world;} public double distanceToSqr(Vec3 p){return eye.distanceToSqr(p);} public Vec3 getEyePosition(){return eye;}
 public Vec3 getViewVector(float t){return new Vec3(0,0,-1);} public ItemStack getMainHandItem(){return hand;} public int getId(){return id;}
}
