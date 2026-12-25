package com.mojang.blaze3d.pipeline;

import net.minecraft.resources.Identifier;
import com.mojang.renderpearl.api.pipeline.*;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** In-memory 26.4 pipeline identity/build stand-in, not a GPU implementation. */
public class RenderPipeline {
    public static final Map<String, RenderPipeline> CREATED = new LinkedHashMap<>();
    public static final Set<String> REJECT_BUILDS = new HashSet<>();
    private final Identifier location;
    private final DepthStencilState depth;
    private RenderPipeline(Identifier location, DepthStencilState depth) { this.location = location; this.depth = depth; }
    public Identifier getLocation() { return location; }
    public DepthStencilState getDepthStencilState() { return depth; }
    public static Builder builder(Snippet... snippets) {
        var builder = new Builder();
        // 26.4: OitMaterials.ENTITY carries DEFAULT depth state; MATRICES_FOG_SNIPPET carries none.
        for (Snippet snippet : snippets) {
            if (snippet != null && snippet.depth != null) builder.depth = snippet.depth;
        }
        return builder;
    }
    public static final class Snippet {
        final DepthStencilState depth;
        private Snippet(DepthStencilState depth) { this.depth = depth; }
        public static Snippet withDepth(DepthStencilState depth) { return new Snippet(depth); }
        public static Snippet plain() { return new Snippet(null); }
    }
    public static final class Builder {
        private Identifier location;
        private DepthStencilState depth;
        public Builder withLocation(Identifier value) { location = value; return this; }
        public Builder withVertexShader(Identifier value) { return this; }
        public Builder withFragmentShader(Identifier value) { return this; }
        public Builder withShaderDefine(String name) { return this; }
        public Builder withShaderDefine(String name, float value) { return this; }
        public Builder withBindGroupLayout(BindGroupLayout layout) { return this; }
        public Builder withCull(boolean value) { return this; }
        public Builder withColorTargetState(ColorTargetState value) { return this; }
        public Builder withVertexBinding(int index, Object format) { return this; }
        public Builder withPrimitiveTopology(PrimitiveTopology value) { return this; }
        public Builder withDepthStencilState(DepthStencilState value) { depth = value; return this; }
        public RenderPipeline build() {
            if (REJECT_BUILDS.contains(String.valueOf(location))) {
                throw new IllegalStateException("fixture rejected pipeline construction: " + location);
            }
            var pipeline = new RenderPipeline(location, depth);
            CREATED.put(String.valueOf(location), pipeline);
            return pipeline;
        }
        public Snippet buildSnippet() { return new Snippet(depth); }
    }
}