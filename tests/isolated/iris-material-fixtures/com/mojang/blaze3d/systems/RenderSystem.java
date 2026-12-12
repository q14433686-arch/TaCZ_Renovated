package com.mojang.blaze3d.systems;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import java.util.ArrayList;
import java.util.List;

/** Records compile requests only; does not implement a GPU or a render thread. */
public final class RenderSystem {
    public static final List<RenderPipeline> COMPILED = new ArrayList<>();
    public static Object getCompiledPipeline(RenderPipeline pipeline) {
        COMPILED.add(pipeline);
        return new Object();
    }
}
