package net.minecraft.world.entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Team;
public class Entity {
    private final EntityType type;
    private final Vec3 pos;
    public Team team;
    public Level level;
    public Entity(EntityType type, double x) { this.type=type; this.pos=new Vec3(x,0,0); }
    public EntityType getType() { return type; }
    public Team getTeam() { return team; }
    public boolean isPickable() { return true; }
    public boolean isSpectator() { return false; }
    public boolean isAlive() { return true; }
    public boolean isPassengerOfSameVehicle(Entity owner) { return false; }
    public Entity getVehicle() { return null; }
    public AABB getBoundingBox() { return new AABB(pos.x); }
    public Vec3 position() { return pos; }
    public float getEyeHeight() { return 1.6f; }
}
