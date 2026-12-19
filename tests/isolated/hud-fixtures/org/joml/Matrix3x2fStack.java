package org.joml;
import java.util.ArrayDeque;
public class Matrix3x2fStack extends Matrix3x2f {
    private final ArrayDeque<Matrix3x2f> saved = new ArrayDeque<>();
    public Matrix3x2fStack pushMatrix() { saved.push(new Matrix3x2f(this)); return this; }
    public Matrix3x2fStack popMatrix() { copy(saved.pop()); return this; }
}
