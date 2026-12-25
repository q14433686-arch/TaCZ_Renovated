package com.tacz.guns.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import java.util.Map;

/** 26.4 OIT material factory fixture: records regular pipeline identity only. */
public final class OitMaterials {
    public static final RenderPipeline.Snippet ENTITY = RenderPipeline.Snippet.withDepth(
            com.mojang.renderpearl.api.pipeline.DepthStencilState.DEFAULT);

    public record Stages(Map<Object, RenderPipeline> pipelines) {}

    public static RenderPipeline.Builder entityBase(boolean clipped, float alphaCutout) {
        return RenderPipeline.builder(ENTITY);
    }

    public static RenderPipeline.Builder additive(RenderPipeline.Builder builder) { return builder; }

    public static Stages build(String name, RenderPipeline.Builder base, boolean overlay, boolean lightmap) {
        return new Stages(Map.of());
    }

    public static RenderSetup.Builder setup(RenderPipeline regular, Stages oit) {
        return RenderSetup.nonOitBuilder(regular);
    }
}