package net.minecraft.world.phys;

import java.util.Objects;

/** Minimal immutable vector with the field shape used by production LR code. */
public final class Vec3 {
    public static final Vec3 ZERO = new Vec3(0, 0, 0);
    public final double x, y, z;
    public Vec3(double x, double y, double z) { this.x = x; this.y = y; this.z = z; }
    public double x() { return x; }
    public double y() { return y; }
    public double z() { return z; }
    public Vec3 add(double x, double y, double z) { return new Vec3(this.x + x, this.y + y, this.z + z); }
    public Vec3 subtract(Vec3 other) { return new Vec3(x - other.x, y - other.y, z - other.z); }
    public Vec3 multiply(double x, double y, double z) { return new Vec3(this.x * x, this.y * y, this.z * z); }
    public Vec3 scale(double factor) { return multiply(factor, factor, factor); }
    public double dot(Vec3 other) { return x * other.x + y * other.y + z * other.z; }
    public double length() { return Math.sqrt(dot(this)); }
    public Vec3 normalize() { double length = length(); return length < 1e-12 ? ZERO : scale(1 / length); }
    @Override public boolean equals(Object value) {
        return value instanceof Vec3 other && Double.compare(x, other.x) == 0
                && Double.compare(y, other.y) == 0 && Double.compare(z, other.z) == 0;
    }
    @Override public int hashCode() { return Objects.hash(x, y, z); }
    @Override public String toString() { return "Vec3[" + x + ", " + y + ", " + z + "]"; }
}
