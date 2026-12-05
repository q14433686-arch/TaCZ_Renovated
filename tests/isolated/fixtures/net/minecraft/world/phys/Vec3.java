package net.minecraft.world.phys;

/** Test double for the simple vector operations used by SpillField; not Minecraft's implementation. */
public final class Vec3 {
    public static final Vec3 ZERO = new Vec3(0, 0, 0);
    public final double x, y, z;

    public Vec3(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public double lengthSqr() { return x * x + y * y + z * z; }
    public Vec3 scale(double factor) { return new Vec3(x * factor, y * factor, z * factor); }
    public Vec3 add(Vec3 other) { return new Vec3(x + other.x, y + other.y, z + other.z); }

    @Override public boolean equals(Object object) {
        if (!(object instanceof Vec3 other)) return false;
        return Double.compare(x, other.x) == 0 && Double.compare(y, other.y) == 0 && Double.compare(z, other.z) == 0;
    }

    @Override public int hashCode() { return java.util.Objects.hash(x, y, z); }
}
