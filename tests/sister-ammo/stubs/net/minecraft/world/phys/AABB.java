package net.minecraft.world.phys;
import java.util.Optional;
public final class AABB {
    private final double hitX;
    public AABB(double hitX) { this.hitX = hitX; }
    public AABB expandTowards(Vec3 v) { return this; }
    public AABB inflate(double amount) { return this; }
    public Optional<Vec3> clip(Vec3 start, Vec3 end) { return hitX >= Math.min(start.x,end.x) && hitX <= Math.max(start.x,end.x) ? Optional.of(new Vec3(hitX,0,0)) : Optional.empty(); }
    public boolean contains(Vec3 pos) { return false; }
}
