package net.minecraft.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.rendertype.RenderType;
import java.util.ArrayList;
import java.util.List;

public class SubmitNodeCollector {
    @FunctionalInterface public interface CustomGeometryRenderer { void render(PoseStack.Pose p, VertexConsumer v); }
    public final List<CustomGeometryRenderer> nodes = new ArrayList<>();
    public List<VertexConsumer.Vertex> lastVertices = List.of();
    public void submitCustomGeometry(PoseStack p, RenderType t, CustomGeometryRenderer r) { nodes.add(r); }
    public int draw() {
        var consumer = new VertexConsumer();
        for (var node : nodes) node.render(new PoseStack.Pose(), consumer);
        lastVertices = List.copyOf(consumer.vertices);
        return consumer.vertices.size() / 4;
    }
}
