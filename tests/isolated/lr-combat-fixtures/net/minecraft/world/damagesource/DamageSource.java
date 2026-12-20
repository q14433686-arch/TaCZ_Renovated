package net.minecraft.world.damagesource;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.Entity;

public class DamageSource {
    private final boolean fire;
    public boolean projectile;
    public Entity direct;
    public DamageSource(boolean fire) { this.fire = fire; }
    public boolean is(Object tag) {
        return fire && tag == DamageTypeTags.IS_FIRE || projectile && tag == DamageTypeTags.IS_PROJECTILE;
    }
    public Entity getDirectEntity() { return direct; }
}
