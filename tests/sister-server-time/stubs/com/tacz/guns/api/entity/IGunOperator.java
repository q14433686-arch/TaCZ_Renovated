package com.tacz.guns.api.entity;
import com.tacz.guns.entity.shooter.ShooterDataHolder; import net.minecraft.world.entity.LivingEntity;
public interface IGunOperator {
 static IGunOperator fromLivingEntity(LivingEntity entity) { return entity.operator; }
 ShooterDataHolder getDataHolder(); boolean needCheckAmmo();
 default ReloadState getSynReloadState() { return new ReloadState(); }
}
