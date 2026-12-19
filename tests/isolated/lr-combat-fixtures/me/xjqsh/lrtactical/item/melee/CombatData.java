package me.xjqsh.lrtactical.item.melee;
public final class CombatData {
 public record MeleeMovement(int delay,double speed) {
  public int getDelay(){return delay;} public double getSpeed(){return speed;}
 }
}
