package com.mojang.blaze3d.vertex;

import org.joml.Matrix4f;

public final class PoseStack {
    private final Pose pose;
    public PoseStack(float x, float y, float z) { pose = new Pose(new Matrix4f(x, y, z)); }
    public Pose last() { return pose; }
    public record Pose(Matrix4f pose) {}
}
