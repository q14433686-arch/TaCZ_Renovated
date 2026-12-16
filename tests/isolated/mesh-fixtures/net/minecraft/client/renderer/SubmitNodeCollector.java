package net.minecraft.client.renderer;
import java.util.*; import com.mojang.blaze3d.vertex.*; import net.minecraft.client.renderer.rendertype.RenderType;
public class SubmitNodeCollector {
    @FunctionalInterface public interface Renderer { void render(PoseStack.Pose pose, VertexConsumer consumer); }
    public record Node(RenderType type, Renderer renderer) {}
    public final List<Node> nodes=new ArrayList<>();
    public void submitCustomGeometry(PoseStack pose, RenderType type, Renderer render){nodes.add(new Node(type,render));}
    public VertexConsumer draw(int index){VertexConsumer v=new VertexConsumer();nodes.get(index).renderer.render(new PoseStack.Pose(),v);return v;}
}
