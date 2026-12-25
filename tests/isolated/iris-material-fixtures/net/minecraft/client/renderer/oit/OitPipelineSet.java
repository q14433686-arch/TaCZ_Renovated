package net.minecraft.client.renderer.oit;

import com.mojang.blaze3d.pipeline.RenderPipeline;

public record OitPipelineSet(RenderPipeline depthBoundsPipeline, RenderPipeline transmittancePipeline, RenderPipeline accumulatePipeline) {}