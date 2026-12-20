package net.neoforged.neoforge.event.entity.living;
import net.minecraft.core.Holder; import net.minecraft.world.effect.MobEffect; import net.minecraft.world.entity.LivingEntity;
public class MobEffectEvent {
 public static class Remove {
  private final LivingEntity entity; private final Holder<MobEffect> effect; private boolean canceled;
  public Remove(LivingEntity e,Holder<MobEffect> f){entity=e;effect=f;}
  public LivingEntity getEntity(){return entity;} public Holder<MobEffect> getEffect(){return effect;}
  public boolean isCanceled(){return canceled;} public void setCanceled(boolean value){canceled=value;}
 }
}
