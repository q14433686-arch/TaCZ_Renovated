package net.minecraft.world.entity; import net.minecraft.world.level.Level; import net.minecraft.world.item.ItemStack;
public class LivingEntity extends Entity { public boolean isRemoved(){return false;} public boolean needsAmmo=true; public ItemStack hand; public com.tacz.guns.resource.modifier.AttachmentCacheProperty cacheProperty; public java.util.UUID getUUID(){return new java.util.UUID(0,1);} public final Level world=new Level(); public int getId(){return 1;} public boolean isDeadOrDying(){return false;}
 public ItemStack getMainHandItem(){return hand;} public float getXRot(){return 0;} public float getYRot(){return 0;} public java.util.Random getRandom(){return new java.util.Random();} public Level level(){return world;}
 public net.minecraft.world.phys.Vec3 getEyePosition(){return new net.minecraft.world.phys.Vec3(0,0,0);} public net.minecraft.world.phys.AABB getBoundingBox(){return new net.minecraft.world.phys.AABB();}
 public net.minecraft.world.entity.ai.attributes.AttributeInstance getAttribute(Object key){return null;} public boolean hasLineOfSight(LivingEntity e){return true;}
 public void push(float x,float y,float z){} public boolean isAlive(){return true;} public void addEffect(Object e){} public void hurt(Object source,float damage){}
 public Pose pose=Pose.STANDING; public boolean passenger,swimming,onGroundBody; public net.minecraft.world.phys.Vec3 deltaMovement=new net.minecraft.world.phys.Vec3(0,0,0);
 public Pose getPose(){return pose;} public boolean isPassenger(){return passenger;} public boolean isSwimming(){return swimming;}
 public boolean onGround(){return onGroundBody;} public net.minecraft.world.phys.Vec3 getDeltaMovement(){return deltaMovement;}
 public void setDeltaMovement(net.minecraft.world.phys.Vec3 movement){deltaMovement=movement;}
 public double getX(){return 0;} public double getY(double d){return 0;} public double getZ(){return 0;}
 public DamageSources damageSources(){return new DamageSources();} public static class DamageSources { public Object playerAttack(Object p){return null;} public Object mobAttack(Object p){return null;} }
}
