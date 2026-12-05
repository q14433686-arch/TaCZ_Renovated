package com.tacz.guns.util;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/** 26.2 uses Entity.invulnerableTime for both living and non-living targets.
 * Clear before EACH projectile/melee/explosion damage segment, without bypassing other rules. */
public final class DamageCooldownUtil {
    private DamageCooldownUtil() {}
    public static void clear(Entity entity) {
        if (entity == null) return;
        entity.invulnerableTime = 0;
        if (entity instanceof LivingEntity living) {
            ((com.tacz.guns.mixin.common.LivingEntityDamageCooldownAccessor) living).tacz$setLastHurt(0.0F);
        }
    }
}
