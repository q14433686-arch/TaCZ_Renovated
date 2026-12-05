package com.mojang.blaze3d.vertex;

import java.util.ArrayList;
import java.util.List;
import org.joml.Matrix4f;

/** Collects raw vertex data; matrices are identity stand-ins, not a GPU renderer. */
public class VertexConsumer {
    public static final class Vertex {
        public float x, y, z, u, v, nx, ny, nz;
        public int color, overlay, light;
    }
    public final List<Vertex> vertices = new ArrayList<>();
    private Vertex current;
    public VertexConsumer addVertex(Matrix4f matrix, float x, float y, float z) {
        current = new Vertex(); current.x = x; current.y = y; current.z = z; vertices.add(current); return this;
    }
    public VertexConsumer setColor(int color) { current.color = color; return this; }
    public VertexConsumer setUv(float u, float v) { current.u = u; current.v = v; return this; }
    public VertexConsumer setOverlay(int value) { current.overlay = value; return this; }
    public VertexConsumer setLight(int value) { current.light = value; return this; }
    public VertexConsumer setNormal(PoseStack.Pose pose, float x, float y, float z) {
        current.nx = x; current.ny = y; current.nz = z; return this;
    }
}
