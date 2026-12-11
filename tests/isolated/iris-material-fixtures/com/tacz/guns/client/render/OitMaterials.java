package com.tacz.guns.client.render;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.oit.OitPipelineSet;
public final class OitMaterials {
    public static RenderPipeline.Builder entityBase(boolean clipped, float alpha) { return RenderPipeline.builder(); }
    public static RenderPipeline.Builder additive(RenderPipeline.Builder builder) { return builder; }
    public static OitPipelineSet build(String name, RenderPipeline.Builder builder, boolean a, boolean b) { return new OitPipelineSet(null, null, null); }
}
