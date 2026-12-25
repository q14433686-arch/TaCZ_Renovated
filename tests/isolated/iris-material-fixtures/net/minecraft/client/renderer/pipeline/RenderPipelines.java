package net.minecraft.client.renderer.pipeline;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.resources.Identifier;

/** 26.4 snippet and vanilla pipeline fixtures. */
public final class RenderPipelines {
    public static final RenderPipeline.Snippet ENTITY_SNIPPET = RenderPipeline.Snippet.withDepth(
            com.mojang.renderpearl.api.pipeline.DepthStencilState.DEFAULT);
    public static final RenderPipeline.Snippet MATRICES_FOG_SNIPPET = RenderPipeline.Snippet.plain();
    public static final RenderPipeline.Snippet OIT_ACCUMULATE_SNIPPET = RenderPipeline.Snippet.plain();
    public static final RenderPipeline.Snippet OIT_DEPTH_BOUNDS_SNIPPET = RenderPipeline.Snippet.plain();
    public static final RenderPipeline.Snippet OIT_TRANSMITTANCE_SNIPPET = RenderPipeline.Snippet.plain();
    public static final RenderPipeline ENTITY_CUTOUT = RenderPipeline.builder(ENTITY_SNIPPET)
            .withLocation(Identifier.parse("minecraft:pipeline/entity_cutout")).build();
    public static final RenderPipeline ENTITY_TRANSLUCENT = RenderPipeline.builder(ENTITY_SNIPPET)
            .withLocation(Identifier.parse("minecraft:pipeline/entity_translucent")).build();
    public static final OitPipelineSet OIT_ENTITY = new OitPipelineSet(ENTITY_CUTOUT, ENTITY_TRANSLUCENT, ENTITY_TRANSLUCENT);
    private RenderPipelines() {}
}