package com.mojang.renderpearl.api.pipeline;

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
    private RenderPipeline(Identifier location) { this.location = location; }
    public Identifier getLocation() { return location; }
    public static Builder builder(Object... snippets) { return new Builder(); }
    public static final class Builder {
        private Identifier location;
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
        public Builder withDepthStencilState(DepthStencilState value) { return this; }
        public RenderPipeline build() {
            if (REJECT_BUILDS.contains(String.valueOf(location))) {
                throw new IllegalStateException("fixture rejected pipeline construction: " + location);
            }
            var pipeline = new RenderPipeline(location);
            CREATED.put(String.valueOf(location), pipeline);
            return pipeline;
        }
    }
}
