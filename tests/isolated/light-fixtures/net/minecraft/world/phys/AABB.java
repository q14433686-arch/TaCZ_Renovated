package net.minecraft.world.phys;
public class AABB {
    public final int slot;
    public AABB(Vec3 a,Vec3 b){this.slot=-1;}
    public AABB(int slot){this.slot=slot;}
    public AABB inflate(double n){return this;}
}
