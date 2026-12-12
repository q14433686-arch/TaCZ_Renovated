package net.minecraft.client.renderer.rendertype;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
public class RenderSetup {
    public static Builder builder(RenderPipeline pipeline){return new Builder();}
    public static class Builder { public RenderSetup createRenderSetup(){return new RenderSetup();} }
}
