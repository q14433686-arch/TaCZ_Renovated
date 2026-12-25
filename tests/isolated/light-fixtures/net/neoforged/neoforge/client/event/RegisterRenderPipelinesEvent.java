package net.neoforged.neoforge.client.event;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
public class RegisterRenderPipelinesEvent {
    public void registerPipeline(RenderPipeline p) {}
    public void registerStaticPipeline(RenderPipeline p, RenderPassLayout layout) {}
}