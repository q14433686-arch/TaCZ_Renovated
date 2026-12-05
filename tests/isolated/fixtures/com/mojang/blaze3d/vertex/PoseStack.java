package com.mojang.blaze3d.vertex;
import org.joml.Matrix4f;
public class PoseStack {
    private final Pose pose = new Pose();
    public Pose last() { return pose; }
    public static class Pose {
        private final Matrix4f matrix = new Matrix4f();
        public Matrix4f pose() { return matrix; }
    }
}
