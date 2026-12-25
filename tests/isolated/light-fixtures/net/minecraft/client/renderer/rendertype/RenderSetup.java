package net.minecraft.client.renderer.rendertype;
import com.mojang.blaze3d.pipeline.RenderPipeline;
public class RenderSetup {
    public static Builder builder(RenderPipeline pipeline){return new Builder();}
    public static Builder nonOitBuilder(RenderPipeline pipeline){return new Builder();}
    public static class Builder { public RenderSetup createRenderSetup(){return new RenderSetup();} }
}