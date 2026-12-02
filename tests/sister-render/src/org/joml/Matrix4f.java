package org.joml;

public final class Matrix4f {
    private final float x, y, z;
    public Matrix4f(float x, float y, float z) { this.x = x; this.y = y; this.z = z; }
    public float m30() { return x; }
    public float m31() { return y; }
    public float m32() { return z; }
}
