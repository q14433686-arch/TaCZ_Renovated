package net.minecraft.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.rendertype.RenderType;
import java.util.ArrayList;
import java.util.List;

public class SubmitNodeCollector {
    @FunctionalInterface public interface CustomGeometryRenderer { void render(PoseStack.Pose p, VertexConsumer v); }
    public final List<CustomGeometryRenderer> nodes = new ArrayList<>();
    public record Outline(net.minecraft.world.phys.AABB box,int color,float width,boolean cull,double x,double y,double z,int order) {}
    public final List<Outline> outlines = new ArrayList<>();
    private int renderOrder;
    public SubmitNodeCollector order(int order){renderOrder=order;return this;}
    public void submitShapeOutline(PoseStack pose, net.minecraft.world.phys.AABB box, RenderType type, int color, float width, boolean cull){
        outlines.add(new Outline(box,color,width,cull,pose.x,pose.y,pose.z,renderOrder));
    }

    public List<VertexConsumer.Vertex> lastVertices = List.of();
    public final List<RenderType> types = new ArrayList<>();
    public void submitCustomGeometry(PoseStack p, RenderType t, CustomGeometryRenderer r) { nodes.add(r); types.add(t); }
    public int draw() {
        var consumer = new VertexConsumer();
        for (var node : nodes) node.render(new PoseStack.Pose(), consumer);
        lastVertices = List.copyOf(consumer.vertices);
        return consumer.vertices.size() / 4;
    }
}
