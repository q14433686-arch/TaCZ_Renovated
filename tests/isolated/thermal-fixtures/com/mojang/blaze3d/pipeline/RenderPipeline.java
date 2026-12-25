package com.mojang.blaze3d.pipeline;

import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.resources.Identifier;

/** 26.4 RenderPipeline moved to blaze3d.pipeline; captures definitions only. */
public final class RenderPipeline {
    public static final List<String> built = new ArrayList<>();
    public final Identifier location, vertex, fragment;
    public final Set<String> defines;
    public final DepthStencilState depth;
    public final boolean cull;
    private RenderPipeline(Builder b) {
        location = b.location; vertex = b.vertex; fragment = b.fragment;
        defines = Set.copyOf(b.defines); depth = b.depth; cull = b.cull;
        built.add(location.toString());
    }
    public static Builder builder(Object... snippets) { return new Builder(); }
    public static final class Builder {
        private Identifier location, vertex, fragment;
        private final Set<String> defines = new LinkedHashSet<>();
        private DepthStencilState depth = DepthStencilState.DEFAULT;
        private boolean cull = true;
        public Builder withLocation(Identifier id) { location = id; return this; }
        public Builder withVertexShader(Identifier id) { vertex = id; return this; }
        public Builder withFragmentShader(Identifier id) { fragment = id; return this; }
        public Builder withShaderDefine(String key) { defines.add(key); return this; }
        public Builder withColorTargetState(ColorTargetState state) { return this; }
        public Builder withDepthStencilState(DepthStencilState state) { depth = state; return this; }
        public Builder withCull(boolean value) { cull = value; return this; }
        public RenderPipeline build() { return new RenderPipeline(this); }
    }
}