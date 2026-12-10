package com.tacz.guns.client.particle.bedrock.particle.world;

import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.tacz.guns.client.particle.bedrock.particle.data.ParticleDescription;
import com.tacz.guns.client.render.scope.ScopeBodyRenderTypes;
import com.tacz.guns.client.render.scope.ScopeMaskTextureHandle;
import com.tacz.guns.compat.iris.IrisCompat;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

import java.util.HashMap;
import java.util.Map;

/** NeoForge-native particle material mapping, including registered additive/emissive clones. */
public final class SnowstormMaterials {
    private record Pass(boolean emissive, boolean clipped) {
    }

    private record Key(Pass pass, Identifier texture) {
    }

    private static final Map<Pass, RenderPipeline> PIPELINES = new HashMap<>();
    private static final Map<Key, RenderType> TYPES = new HashMap<>();

    private SnowstormMaterials() {
    }

    public static RenderType type(ParticleDescription description, boolean clipped, boolean hand) {
        Identifier texture = description.getTexture();
        return switch (description.getMaterial()) {
            case PARTICLES_OPAQUE -> clipped
                    ? ScopeBodyRenderTypes.clipped(texture)
                    : RenderTypes.entityCutout(texture);
            case PARTICLES_ALPHA, PARTICLES_BLEND -> clipped
                    ? ScopeBodyRenderTypes.flashTranslucent(texture)
                    : RenderTypes.entityTranslucent(texture);
            case ENERGY_SWIRL -> clipped
                    ? ScopeBodyRenderTypes.flashSwirlClipped(texture)
                    : RenderTypes.energySwirl(texture, 1, 1);
            case PARTICLES_ADD -> additive(texture, clipped, false);
            case PARTICLES_EMISSIVE -> additive(texture, clipped, true);
        };
    }

    private static RenderType additive(Identifier texture, boolean clipped, boolean emissive) {
        Pass pass = new Pass(emissive, clipped);
        return TYPES.computeIfAbsent(new Key(pass, texture), key -> {
            var setup = RenderSetup.builder(PIPELINES.computeIfAbsent(pass, SnowstormMaterials::pipeline))
                    .withTexture("Sampler0", texture).useLightmap().useOverlay().sortOnUpload();
            if (clipped) setup.withTexture(ScopeBodyRenderTypes.maskSamplerName(), ScopeMaskTextureHandle.ID);
            return RenderType.create("tacz_snowstorm_" + (emissive ? "emissive" : "add") + (clipped ? "_clipped" : ""),
                    setup.createRenderSetup());
        });
    }

    private static RenderPipeline pipeline(Pass pass) {
        String name = "snowstorm_" + (pass.emissive ? "emissive" : "add") + (pass.clipped ? "_clipped" : "");
        Identifier shader = Identifier.parse(pass.clipped ? "tacz:core/scope_body" : "minecraft:core/entity");
        var builder = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
                .withLocation(Identifier.parse("tacz:pipeline/" + name))
                .withVertexShader(shader).withFragmentShader(shader)
                .withBindGroupLayout(BindGroupLayouts.SAMPLER1).withCull(false)
                .withShaderDefine("ALPHA_CUTOUT", 0.1f)
                .withColorTargetState(new ColorTargetState(BlendFunction.ADDITIVE));
        if (pass.emissive) {
            builder.withShaderDefine("EMISSIVE").withShaderDefine("NO_CARDINAL_LIGHTING")
                    .withDepthStencilState(DepthStencilState.DEFAULT);
        } else {
            builder.withShaderDefine("PER_FACE_LIGHTING")
                    .withDepthStencilState(new DepthStencilState(DepthStencilState.DEFAULT.depthTest(), false));
        }
        if (pass.clipped) {
            builder.withShaderDefine("SCOPE_MASK").withBindGroupLayout(ScopeBodyRenderTypes.maskSamplerLayout());
        }
        RenderPipeline pipeline = builder.build();
        if (pass.clipped) IrisCompat.assignScopePipelineToHand(pipeline, name);
        return pipeline;
    }

    public static void registerPipelines(RegisterRenderPipelinesEvent event) {
        for (boolean emissive : new boolean[]{false, true}) {
            for (boolean clipped : new boolean[]{false, true}) {
                event.registerPipeline(pipeline(new Pass(emissive, clipped)));
            }
        }
    }

    public static void clearTextures() {
        TYPES.clear();
    }
}
