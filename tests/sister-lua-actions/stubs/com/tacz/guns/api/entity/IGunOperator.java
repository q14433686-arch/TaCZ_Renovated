package com.tacz.guns.api.entity;
import net.minecraft.world.entity.LivingEntity; import com.tacz.guns.resource.modifier.AttachmentCacheProperty;
public interface IGunOperator {
 boolean needCheckAmmo(); default boolean consumesAmmoOrNot(){return needCheckAmmo();}
 default AttachmentCacheProperty getCacheProperty(){return null;} default boolean nextBulletIsTracer(int n){return false;}
 static IGunOperator fromLivingEntity(LivingEntity e){ return new IGunOperator() { public boolean needCheckAmmo(){return e.needsAmmo;} public AttachmentCacheProperty getCacheProperty(){return e.cacheProperty;} }; }
}
