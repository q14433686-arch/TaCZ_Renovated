package com.tacz.guns.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.*;
import com.tacz.guns.client.render.scope.ScopeBodyRenderTypes;
import com.tacz.guns.client.render.scope.ScopeMaskTextureHandle;
import com.tacz.guns.client.render.scope.ScopePipelinePrewarm;
import com.tacz.guns.compat.iris.IrisCompat;
import net.minecraft.client.renderer.BindGroupLayouts;
import com.tacz.guns.client.render.OitMaterials.Stages;
import net.minecraft.client.renderer.rendertype.*;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

/** Self-lit surfaces, not a higher column in a shader pack's coloured block lightmap.
 * Own the Iris registrations: remapping vanilla ENERGY_SWIRL or ENTITY_TRANSLUCENT would
 * change unrelated entities. Keep the original strip UVs, alpha and aperture coverage. */
public final class FlashMaterials {
    private enum Layer { SWIRL, STRIP, REFLECTION, SURFACE, SURFACE_MODEL }
    private static boolean surfaceLayer(Layer layer) { return layer == Layer.SURFACE || layer == Layer.SURFACE_MODEL; }
    private record Pass(Layer layer, boolean clipped) {}
    private record Key(Pass pass, Identifier texture, int uvOffset) {}
    private static final Map<Pass, RenderPipeline> PIPELINES = new HashMap<>();
    private static final Map<Pass, Stages> OIT = new HashMap<>();
    private static final Map<Key, RenderType> TYPES = new HashMap<>();

    public static RenderType swirl(Identifier texture, boolean clipped, int uvOffset) {
        if (!IrisCompat.hasActiveIrisPack()) return clipped ? ScopeBodyRenderTypes.swirlClipped(texture, uvOffset)
                : RenderTypes.energySwirl(texture, uvOffset, uvOffset);
        return type(Layer.SWIRL, texture, clipped, uvOffset);
    }

    public static RenderType legacyStrip(Identifier texture, boolean clipped) {
        if (!IrisCompat.hasActiveIrisPack()) return clipped ? ScopeBodyRenderTypes.flashTranslucent(texture)
                : RenderTypes.entityTranslucent(texture);
        return type(Layer.STRIP, texture, clipped, 0);
    }

    /** Only the additional reflected light. An equal-depth replay cannot light a pixel where
     * the original hand was occluded or discarded by the lens. No depth, normal or material writes. */
    public static RenderType reflection(Identifier texture) { return type(Layer.REFLECTION, texture, false, 0); }

    /** A soft receiver decal in the world pass; keep terrain depth and destination alpha. */
    public static RenderType surface() { return surface(SURFACE_TEXTURE); }
    public static RenderType surface(Identifier albedo) { return type(Layer.SURFACE, albedo, false, 0); }
    /** Block-model overlays (grass, flowers, saplings) must keep vanilla back-face culling:
     * a cross model contains both faces per plane, and drawing both stacks the mirrored
     * back-face texture over the front one (a front/back-swapped double exposure). */
    public static RenderType surfaceModel(Identifier albedo) { return type(Layer.SURFACE_MODEL, albedo, false, 0); }
    private static final Identifier SURFACE_TEXTURE = Identifier.parse("tacz:textures/effect/surface_white.png");

    private static RenderType type(Layer layer, Identifier texture, boolean clipped, int uvOffset) {
        return TYPES.computeIfAbsent(new Key(new Pass(layer, clipped), texture, uvOffset), key -> {
            var setup = OitMaterials.setup(PIPELINES.computeIfAbsent(key.pass, FlashMaterials::pipeline),
                    OIT.computeIfAbsent(key.pass, FlashMaterials::oit))
                    .withTexture("Sampler0", texture).useLightmap();
            boolean surface = surfaceLayer(layer);
            if (!surface) setup.sortOnUpload(); // additive terrain faces need no depth sort
            // Every layer blends, so with Improved Transparency (OIT) on, a world submit lands in the
            // level OIT phase. Without a set, vanilla throws "Render type tacz_muzzle_surface does not
            // have OIT pipelines set up" (surface light, third-person flashes, world Snowstorm swirls).
            // Iris's synthesized ENTITY program samples UV1 even for emissive surfaces.
            // Bind the actual neutral overlay texel, never an unrelated or unbound sampler.
            if (surface) setup.useOverlay();
            if (clipped) setup.withTexture(ScopeBodyRenderTypes.maskSamplerName(), ScopeMaskTextureHandle.ID);
            if (layer == Layer.SWIRL) setup.setTextureTransform(new TextureTransform.OffsetTextureTransform(uvOffset, uvOffset));
            return RenderType.create("tacz_muzzle_" + layer.name().toLowerCase(java.util.Locale.ROOT), setup.createRenderSetup());
        });
    }

    private static RenderPipeline pipeline(Pass pass) {
        var shader = Identifier.parse(pass.clipped ? "tacz:core/scope_body" : "minecraft:core/entity");
        var name = pass.layer.name().toLowerCase(java.util.Locale.ROOT) + (pass.clipped ? "_clipped" : "");
        boolean surface = surfaceLayer(pass.layer);
        var b = RenderPipeline.builder(OitMaterials.ENTITY)
                .withLocation(Identifier.parse("tacz:pipeline/muzzle_" + name))
                .withVertexShader(shader).withFragmentShader(shader)
                // Model overlays reuse vanilla's winding, so keep culling on; terrain patches stay double-sided.
                .withCull(pass.layer == Layer.SURFACE_MODEL)
                .withShaderDefine("ALPHA_CUTOUT", surface ? .001f : .1f).withShaderDefine("EMISSIVE")
                .withShaderDefine("NO_CARDINAL_LIGHTING")
                .withColorTargetState(new ColorTargetState(pass.layer == Layer.STRIP ? BlendFunction.TRANSLUCENT : BlendFunction.ADDITIVE));
        if (!surface) b.withShaderDefine("NO_OVERLAY");
        if (surface) b.withBindGroupLayout(BindGroupLayouts.SAMPLER1)
                .withDepthStencilState(new DepthStencilState(DepthStencilState.DEFAULT.depthTest(), false))
                .withColorTargetState(new ColorTargetState(new BlendFunction(BlendFactor.SRC_ALPHA, BlendFactor.ONE, BlendFactor.ZERO, BlendFactor.ONE)));
        if (pass.layer == Layer.SWIRL) b.withShaderDefine("APPLY_TEXTURE_MATRIX");
        if (pass.layer == Layer.REFLECTION) b.withDepthStencilState(new DepthStencilState(CompareOp.EQUAL, false));
        if (pass.clipped) b.withShaderDefine("SCOPE_MASK").withBindGroupLayout(ScopeBodyRenderTypes.maskSamplerLayout());
        var pipeline = b.build();
        IrisCompat.assignEmissivePipeline(pipeline);
        ScopePipelinePrewarm.touch(pipeline);
        return pipeline;
    }
    /** Same defines as {@link #pipeline}; only STRIP is alpha-blended, the rest add {@code rgb * a}. */
    private static Stages oit(Pass pass) {
        boolean surface = surfaceLayer(pass.layer);
        var base = OitMaterials.entityBase(pass.clipped, surface ? .001f : .1f)
                .withShaderDefine("EMISSIVE").withShaderDefine("NO_CARDINAL_LIGHTING");
        if (pass.layer == Layer.SURFACE_MODEL) base.withCull(true);
        boolean overlay = surface;
        if (!overlay) base.withShaderDefine("NO_OVERLAY");
        if (pass.layer == Layer.SWIRL) base.withShaderDefine("APPLY_TEXTURE_MATRIX");
        if (pass.layer != Layer.STRIP) OitMaterials.additive(base);
        return OitMaterials.build("muzzle_" + pass.layer.name().toLowerCase(java.util.Locale.ROOT)
                + (pass.clipped ? "_clipped" : ""), base, overlay, false);
    }
    public static void clearTextures() { TYPES.clear(); }
    private FlashMaterials() {}
}
