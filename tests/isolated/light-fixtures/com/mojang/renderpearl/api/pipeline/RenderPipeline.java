package com.mojang.renderpearl.api.pipeline;
import net.minecraft.resources.Identifier;
public class RenderPipeline {
    public static Builder builder(Object... snippets){return new Builder();}
    public static class Builder {
        public Builder withLocation(Identifier id){return this;}
        public Builder withDepthStencilState(DepthStencilState state){return this;}
        public Builder withColorTargetState(ColorTargetState state){return this;}
        public RenderPipeline build(){return new RenderPipeline();}
    }
}
