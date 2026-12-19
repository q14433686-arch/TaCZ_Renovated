package net.neoforged.neoforge.event.entity.living;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
/** Synthetic pre-damage event; it does not implement the NeoForge damage pipeline. */
public class LivingDamageEvent {
 public static class Pre {
  private final LivingEntity entity;
  private final DamageSource source;
  private float damage;
  public Pre(LivingEntity entity,DamageSource source,float damage){this.entity=entity;this.source=source;this.damage=damage;}
  public LivingEntity getEntity(){return entity;}
  public DamageSource getSource(){return source;}
  public float getNewDamage(){return damage;}
  public void setNewDamage(float value){damage=value;}
 }
}
