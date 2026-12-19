package net.minecraft.world.phys;
import java.util.Objects;
public final class Vec3 {
 public static final Vec3 ZERO = new Vec3(0,0,0);
 public final double x,y,z;
 public Vec3(double x,double y,double z){this.x=x;this.y=y;this.z=z;}
 public double distanceTo(Vec3 v){return Math.sqrt(Math.pow(x-v.x,2)+Math.pow(y-v.y,2)+Math.pow(z-v.z,2));}
 @Override public boolean equals(Object o){return o instanceof Vec3 v && x==v.x && y==v.y && z==v.z;}
 @Override public int hashCode(){return Objects.hash(x,y,z);}
}
