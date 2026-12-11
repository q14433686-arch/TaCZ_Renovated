package net.minecraft.client.renderer.oit;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
public record OitPipelineSet(RenderPipeline depthBoundsPipeline, RenderPipeline transmittancePipeline, RenderPipeline accumulatePipeline) {}
