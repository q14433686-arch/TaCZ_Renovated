package net.neoforged.neoforge.event.entity.living;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.damagesource.DamageContainer;

/** Only the methods needed to compile the production mixin. */
public class LivingShieldBlockEvent {
    public LivingShieldBlockEvent(LivingEntity entity, DamageContainer container, float blocked, boolean original) {}
    public void setBlocked(boolean value) {}
    public boolean getBlocked() { return true; }
    public float getBlockedDamage() { return 0F; }
    public void setBlockedDamage(float value) {}
    public int shieldDamage() { return -1; }
    public void setShieldDamage(int value) {}
}
