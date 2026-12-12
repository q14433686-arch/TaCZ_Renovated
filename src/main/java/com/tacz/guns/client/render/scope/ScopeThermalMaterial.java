package com.tacz.guns.client.render.scope;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.tacz.guns.GunMod;
import com.tacz.guns.compat.iris.IrisCompat;
import com.tacz.guns.config.client.RenderConfig;
import com.tacz.guns.mixin.client.ThermalRenderSetupAccessor;
import com.tacz.guns.mixin.client.ThermalRenderTypeAccessor;
import com.tacz.guns.mixin.client.ThermalTextureBindingAccessor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityTypes;
import java.util.HashMap;
import java.util.Map;

/** The heat mask stores surface coverage, not the optical material's translucency.
 * Replay the same model/pose/UVs with texture cutout coverage and ordinary depth testing. */
final class ScopeThermalMaterial {
    // Keep the existing pipeline unchanged when the experiment is off or no pack is detected.
    private static final RenderPipeline COVERAGE = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
            .withLocation(Identifier.parse("tacz:pipeline/thermal_coverage"))
            .withVertexShader(Identifier.parse("tacz:core/scope_body"))
            .withFragmentShader(Identifier.parse("tacz:core/thermal_coverage"))
            .withShaderDefine("EMISSIVE")
            .withShaderDefine("NO_OVERLAY")
            .withShaderDefine("NO_CARDINAL_LIGHTING")
            .withColorTargetState(ColorTargetState.DEFAULT)
            .withCull(false)
            .build();

    /** Both shifted variants have distinct identities so the same texture can safely
     * be used by different entities and clip conventions in consecutive frames. */
    private enum Variant { NATIVE, PACK, PACK_SHIFTED_ZERO_TO_ONE, PACK_SHIFTED_NEGATIVE_ONE_TO_ONE }
    private record Key(Identifier texture, Variant variant) {}
    private static final Map<Key, RenderType> TYPES = new HashMap<>();
    private static boolean loggedExperimental, loggedUnknownClipRange;

    /** Construct experimental definitions only after a textured model opts in.
     * All three offsets are tolerances, not a guarantee that occluders remain opaque. */
    private static final class Experimental {
        static final RenderPipeline BIASED = coverage("tacz:pipeline/thermal_coverage_biased", false, false);
        static final RenderPipeline SHIFTED_ZERO = coverage("tacz:pipeline/thermal_coverage_shifted_zero", true, true);
        static final RenderPipeline SHIFTED_NEGATIVE = coverage("tacz:pipeline/thermal_coverage_shifted_negative", true, false);

        private static RenderPipeline coverage(String location, boolean faceShift, boolean zeroToOne) {
            var builder = RenderPipeline.builder(RenderPipelines.ENTITY_SNIPPET)
                    .withLocation(Identifier.parse(location))
                    .withVertexShader(Identifier.parse("tacz:core/thermal_coverage"))
                    .withFragmentShader(Identifier.parse("tacz:core/thermal_coverage"))
                    .withShaderDefine("EMISSIVE")
                    .withShaderDefine("NO_OVERLAY")
                    .withShaderDefine("NO_CARDINAL_LIGHTING")
                    .withShaderDefine("THERMAL_DEPTH_NUDGE")
                    .withColorTargetState(ColorTargetState.DEFAULT)
                    .withDepthStencilState(new DepthStencilState(
                            DepthStencilState.DEFAULT.depthTest(), DepthStencilState.DEFAULT.writeDepth(), 2f, 2f))
                    .withCull(false);
            if (faceShift) {
                builder.withShaderDefine("THERMAL_FACE_SHIFT");
                if (zeroToOne) builder.withShaderDefine("THERMAL_Z_ZERO_TO_ONE");
            }
            return builder.build();
        }
    }

    private ScopeThermalMaterial() {}

    private static Variant variantFor(Object renderState) {
        if (!RenderConfig.SCOPE_THERMAL_EXPERIMENTAL_DEPTH_COMPENSATION.get()
                || !IrisCompat.isUsingRenderPack()) return Variant.NATIVE;
        if (renderState instanceof EntityRenderState state
                && (state.entityType == EntityTypes.SLIME || state.entityType == EntityTypes.CHICKEN)) {
            // Do not guess the clip convention if the device is not ready. Retry on
            // the next submit instead of permanently caching a possibly wrong variant.
            try {
                return RenderSystem.getDevice().getDeviceInfo().isZZeroToOne()
                        ? Variant.PACK_SHIFTED_ZERO_TO_ONE : Variant.PACK_SHIFTED_NEGATIVE_ONE_TO_ONE;
            } catch (RuntimeException | LinkageError ex) {
                if (!loggedUnknownClipRange) {
                    loggedUnknownClipRange = true;
                    GunMod.LOGGER.warn("[TACZ Scope] Cannot determine the thermal clip range; "
                            + "this slime/chicken replay uses the existing pipeline and will retry.", ex);
                }
                return Variant.NATIVE;
            }
        }
        return Variant.PACK;
    }

    static ModelFeatureRenderer.Submit<?> coverage(ModelFeatureRenderer.Submit<?> model) {
        // Replay every eligible body with the sensor material, including the opaque
        // slime core. Reusing its optical/Iris material makes the face nearest the
        // copied scene depth disappear while translucent/back faces remain hot.
        var setup = ((ThermalRenderTypeAccessor)(Object)model.renderType()).tacz$thermalSetup();
        var binding = ((ThermalRenderSetupAccessor)(Object)setup).tacz$thermalTextures().get("Sampler0");
        // Nonstandard model shaders without a base texture keep their existing replay.
        if (!(binding instanceof ThermalTextureBindingAccessor texture)) return model;
        Variant variant = variantFor(model.state());
        if (variant != Variant.NATIVE && !loggedExperimental) {
            loggedExperimental = true;
            GunMod.LOGGER.warn("[TACZ Scope] Experimental thermal depth compensation is active. "
                    + "Heat can show through occluders; disable ScopeThermalExperimentalDepthCompensation to revert.");
        }
        var type = TYPES.computeIfAbsent(new Key(texture.tacz$thermalTexture(), variant), key -> RenderType.create(
                switch (key.variant()) {
                    case NATIVE -> "tacz_thermal_coverage";
                    case PACK -> "tacz_thermal_coverage_biased";
                    case PACK_SHIFTED_ZERO_TO_ONE -> "tacz_thermal_coverage_shifted_zero";
                    case PACK_SHIFTED_NEGATIVE_ONE_TO_ONE -> "tacz_thermal_coverage_shifted_negative";
                },
                RenderSetup.builder(switch (key.variant()) {
                    case NATIVE -> COVERAGE;
                    case PACK -> Experimental.BIASED;
                    case PACK_SHIFTED_ZERO_TO_ONE -> Experimental.SHIFTED_ZERO;
                    case PACK_SHIFTED_NEGATIVE_ONE_TO_ONE -> Experimental.SHIFTED_NEGATIVE;
                }).withTexture("Sampler0", key.texture()).createRenderSetup()));
        return copy(model, type);
    }

    private static <S> ModelFeatureRenderer.Submit<S> copy(ModelFeatureRenderer.Submit<S> model, RenderType type) {
        return new ModelFeatureRenderer.Submit<>(type, model.pose(), model.model(), model.state(),
                model.lightCoords(), model.overlayCoords(), model.tintedColor(), model.uvMapping(), model.sheetedDecalPose());
    }

    static void clear() { TYPES.clear(); }
}
