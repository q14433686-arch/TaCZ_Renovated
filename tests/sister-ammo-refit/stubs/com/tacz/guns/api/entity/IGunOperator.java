package com.tacz.guns.api.entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
public interface IGunOperator {
 boolean needCheckAmmo();
 default void unloadAmmo() { }
 static IGunOperator fromLivingEntity(LivingEntity entity) {
  return new IGunOperator() {
   public boolean needCheckAmmo(){return entity.needsAmmo && (!(entity instanceof Player player) || !player.isCreative());}
   public void unloadAmmo(){entity.unloadHook.run();}
  };
 }
}
