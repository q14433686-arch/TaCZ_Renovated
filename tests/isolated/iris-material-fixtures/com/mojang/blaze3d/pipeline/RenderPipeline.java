package com.mojang.blaze3d.pipeline;
import com.mojang.blaze3d.PrimitiveTopology;

import net.minecraft.resources.Identifier;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/** In-memory pipeline identity/build stand-in, not a GPU implementation. */
public class RenderPipeline {
    public static final Map<String, RenderPipeline> CREATED = new LinkedHashMap<>();
    public static final Set<String> REJECT_BUILDS = new HashSet<>();
    private final Identifier location;
    private final DepthStencilState depth;
    private RenderPipeline(Identifier location, DepthStencilState depth) { this.location = location; this.depth = depth; }
    public Identifier getLocation() { return location; }
    public DepthStencilState getDepthStencilState() { return depth; }
    public static Builder builder(Object... snippets) {
        var builder = new Builder();
        // Fixed 26.3's ENTITY_SNIPPET inherits DEFAULT (GREATER_OR_EQUAL, depth writes).
        for (Object snippet : snippets) {
            if (snippet == net.minecraft.client.renderer.RenderPipelines.ENTITY_SNIPPET) builder.depth = DepthStencilState.DEFAULT;
        }
        return builder;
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
    }
}
