package net.minecraft.world.phys;
public class Vec3 { public double x,y,z; public Vec3(double x,double y,double z){this.x=x;this.y=y;this.z=z;} public double horizontalDistance(){return Math.sqrt(x*x+z*z);} }
