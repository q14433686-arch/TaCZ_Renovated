package net.minecraft.world.entity;
import net.minecraft.world.phys.Vec3;
public class Entity {
 public boolean alive, ground, sprint, sneak; public Vec3 velocity=new Vec3(0,0,0);
 public boolean isAlive(){return alive;} public boolean onGround(){return ground;}
 public boolean isSprinting(){return sprint;} public boolean isShiftKeyDown(){return sneak;}
 public Vec3 getDeltaMovement(){return velocity;}
}
