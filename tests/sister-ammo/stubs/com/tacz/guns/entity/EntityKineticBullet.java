package com.tacz.guns.entity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
public final class EntityKineticBullet extends Projectile {
    public EntityKineticBullet(Level level, Entity owner) { super(level, owner); }
    public static final class EntityResult {
        private final Entity entity;
        private final Vec3 pos;
        private final boolean headshot;
        public EntityResult(Entity entity, Vec3 pos, boolean headshot) { this.entity=entity; this.pos=pos; this.headshot=headshot; }
        public Entity getEntity() { return entity; }
        public Vec3 getHitPos() { return pos; }
        public boolean isHeadshot() { return headshot; }
    }
}
