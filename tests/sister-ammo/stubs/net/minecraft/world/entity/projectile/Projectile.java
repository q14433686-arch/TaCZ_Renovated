package net.minecraft.world.entity.projectile;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
public class Projectile extends Entity {
    private final Entity owner;
    public Projectile(Level level, Entity owner) { super(new EntityType(), 0); this.level=level; this.owner=owner; }
    public Entity getOwner() { return owner; }
    public Level level() { return level; }
    public Vec3 getDeltaMovement() { return new Vec3(10,0,0); }
}
