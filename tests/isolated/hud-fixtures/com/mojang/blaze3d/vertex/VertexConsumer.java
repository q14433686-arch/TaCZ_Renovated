package com.mojang.blaze3d.vertex;
import org.joml.Matrix3x2f;
public interface VertexConsumer {
    VertexConsumer addVertexWith2DPose(Matrix3x2f pose, float x, float y);
    VertexConsumer setColor(int color);
}
