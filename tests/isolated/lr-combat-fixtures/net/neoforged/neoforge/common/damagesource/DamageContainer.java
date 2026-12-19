package net.neoforged.neoforge.common.damagesource;

import net.minecraft.world.damagesource.DamageSource;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;

/** API-shaped fixture; the real NeoForge damage pipeline is not loaded. */
public class DamageContainer {
    public DamageContainer(DamageSource source, float damage) {}
    public void setBlockedDamage(LivingShieldBlockEvent event) {}
}
