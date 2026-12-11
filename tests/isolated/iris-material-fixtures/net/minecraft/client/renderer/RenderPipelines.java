package net.minecraft.client.renderer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.resources.Identifier;
public final class RenderPipelines {
    public static final Object ENTITY_SNIPPET = new Object(), WORLD_TEXT_SNIPPET = new Object(),
            MATRICES_FOG_SNIPPET = new Object(), OIT_ENTITY_SNIPPET = new Object(), OIT_ACCUMULATE_SNIPPET = new Object();
    public static final RenderPipeline ENTITY_CUTOUT = RenderPipeline.builder().withLocation(Identifier.parse("minecraft:pipeline/entity_cutout")).build();
    public static final RenderPipeline ENTITY_TRANSLUCENT = RenderPipeline.builder().withLocation(Identifier.parse("minecraft:pipeline/entity_translucent")).build();
    public static final OitPipelineSet OIT_ENTITY = new OitPipelineSet(ENTITY_CUTOUT, ENTITY_TRANSLUCENT, ENTITY_TRANSLUCENT);
}
