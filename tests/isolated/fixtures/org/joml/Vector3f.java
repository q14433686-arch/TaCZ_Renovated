package org.joml;

/** Test double for the storage operations used by FirstPersonRenderMath; not JOML. */
public final class Vector3f {
    public float x, y, z;

    public Vector3f() { this(0, 0, 0); }
    public Vector3f(float x, float y, float z) { set(x, y, z); }
    public Vector3f set(float x, float y, float z) {
        this.x = x;
        this.y = y;
        this.z = z;
        return this;
    }

    @Override public boolean equals(Object object) {
        if (!(object instanceof Vector3f other)) return false;
        return Float.compare(x, other.x) == 0 && Float.compare(y, other.y) == 0 && Float.compare(z, other.z) == 0;
    }

    @Override public int hashCode() { return java.util.Objects.hash(x, y, z); }
}
