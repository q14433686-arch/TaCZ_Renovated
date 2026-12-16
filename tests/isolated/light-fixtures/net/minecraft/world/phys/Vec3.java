package net.minecraft.world.phys;
import net.minecraft.core.*; import org.joml.Vector3f;
public final class Vec3 {
 public static final Vec3 ZERO=new Vec3(0,0,0); public final double x,y,z;
 public Vec3(double x,double y,double z){this.x=x;this.y=y;this.z=z;} public Vec3(Vector3f v){this(v.x,v.y,v.z);}
 public static Vec3 atCenterOf(BlockPos p){return new Vec3(p.x()+.5,p.y()+.5,p.z()+.5);}
 public Vec3 add(Vec3 p){return add(p.x,p.y,p.z);} public Vec3 add(double dx,double dy,double dz){return new Vec3(x+dx,y+dy,z+dz);}
 public Vec3 relative(Direction d,double n){return add(d.getStepX()*n,d.getStepY()*n,d.getStepZ()*n);}
 public Vec3 scale(double n){return new Vec3(x*n,y*n,z*n);} public double dot(Vec3 p){return x*p.x+y*p.y+z*p.z;}
 public double lengthSqr(){return dot(this);} public Vec3 normalize(){double d=Math.sqrt(lengthSqr());return d==0?ZERO:scale(1/d);}
 public double distanceToSqr(Vec3 p){double dx=x-p.x,dy=y-p.y,dz=z-p.z;return dx*dx+dy*dy+dz*dz;}
 public double distanceTo(Vec3 p){return Math.sqrt(distanceToSqr(p));} public boolean isFinite(){return Double.isFinite(x)&&Double.isFinite(y)&&Double.isFinite(z);}
}
