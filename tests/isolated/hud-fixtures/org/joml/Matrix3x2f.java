package org.joml;

/** Only the axis-aligned transforms exercised by this renderer fixture. */
public class Matrix3x2f {
    protected float sx = 1, sy = 1, tx, ty;
    public Matrix3x2f() {}
    public Matrix3x2f(Matrix3x2f other) { copy(other); }
    protected void copy(Matrix3x2f other) { sx = other.sx; sy = other.sy; tx = other.tx; ty = other.ty; }
    public Matrix3x2f translate(float x, float y) { tx += sx * x; ty += sy * y; return this; }
    public Matrix3x2f scale(float x, float y) { sx *= x; sy *= y; return this; }
    public float x(float x) { return sx * x + tx; }
    public float y(float y) { return sy * y + ty; }
}
