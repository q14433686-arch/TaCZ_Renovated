package com.mojang.blaze3d.systems;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import java.util.ArrayList;
import java.util.List;

/** Records compile requests only; does not implement a GPU or a render thread. */
public final class RenderSystem {
    public static final List<RenderPipeline> COMPILED = new ArrayList<>();
    public static Object getCompiledPipeline(RenderPipeline pipeline, RenderPassLayout.Subpass subpass) {
        COMPILED.add(pipeline);
        return new Object();
    }
}