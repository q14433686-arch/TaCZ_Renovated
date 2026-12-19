package net.neoforged.neoforge.event.entity.player;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
/** Synthetic critical-hit event; dispatch/attack timing are not modeled. */
public class CriticalHitEvent {
 private final Player player;
 private final Entity target;
 private final float vanilla;
 private boolean critical;
 private float multiplier;
 public CriticalHitEvent(Player player,Entity target,float vanilla,boolean critical){
  this.player=player;this.target=target;this.vanilla=vanilla;this.multiplier=vanilla;this.critical=critical;
 }
 public Player getEntity(){return player;}
 public Entity getTarget(){return target;}
 public float getVanillaMultiplier(){return vanilla;}
 public boolean isCriticalHit(){return critical;}
 public void setCriticalHit(boolean value){critical=value;}
 public float getDamageMultiplier(){return multiplier;}
 public void setDamageMultiplier(float value){multiplier=value;}
}
