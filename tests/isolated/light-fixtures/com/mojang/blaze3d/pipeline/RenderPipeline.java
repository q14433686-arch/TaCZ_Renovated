package com.mojang.blaze3d.pipeline;

import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import net.minecraft.resources.Identifier;

/** 26.4 RenderPipeline stand-in for light/outline definition tests. */
public class RenderPipeline {
    public Identifier location;
    public DepthStencilState depth;
    public boolean cull;
    public PrimitiveTopology topology;
    public static Builder builder(Object... snippets) { return new Builder(); }
    public static class Builder {
        private final RenderPipeline result = new RenderPipeline();
        public Builder withLocation(Identifier id) { result.location = id; return this; }
        public Builder withVertexShader(Object id) { return this; }
        public Builder withFragmentShader(Object id) { return this; }
        public Builder withCull(boolean value) { result.cull = value; return this; }
        public Builder withVertexBinding(int index, Object format) { return this; }
        public Builder withPrimitiveTopology(PrimitiveTopology value) { result.topology = value; return this; }
        public Builder withDepthStencilState(DepthStencilState state) { result.depth = state; return this; }
        public Builder withColorTargetState(ColorTargetState state) { return this; }
        public RenderPipeline build() { return result; }
    }
}