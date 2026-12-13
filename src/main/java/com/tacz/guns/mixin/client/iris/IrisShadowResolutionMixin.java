package com.tacz.guns.mixin.client.iris;

import com.tacz.guns.GunMod;
import com.tacz.guns.compat.iris.IrisScopePipelineCompat;
import com.tacz.guns.config.client.RenderConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 给镜内那一遍配一张更小的阴影贴图。
 *
 * <p>缩小分辨率会减少贴图 texel 数，但实际帧耗还受光影包和场景影响，不能由面积
 * 直接推算。此软钩子旨在只影响独立瞄具管线，不主动改主画面。
 *
 * <p>窗口极其关键：仅在 {@link IrisScopePipelineCompat#prewarmIfNeeded()} 准备瞄具
 * 管线的窗口内尝试缩放 {@code PackShadowDirectives#getResolution()}；窗口外不干预。
 * 各 Iris 版本读取阴影配置的实际时机可能不同，钩子未命中或读取发生在窗口之外时
 * 不保证生效。见 {@link IrisScopePipelineCompat#isBuildingScopePipeline()}。
 */
@Mixin(targets = "net.irisshaders.iris.shaderpack.properties.PackShadowDirectives", remap = false)
public abstract class IrisShadowResolutionMixin {

    @Unique
    private static boolean tacz$logged;

    @Inject(method = "getResolution", at = @At("RETURN"), cancellable = true, require = 0)
    private void tacz$smallerShadowMapForScopePass(CallbackInfoReturnable<Integer> cir) {
        if (!IrisScopePipelineCompat.isBuildingScopePipeline()) {
            return;
        }
        // Report even at scale 1.0; this only diagnoses whether the soft hook ran.
        IrisScopePipelineCompat.noteShadowResolutionIntercepted();
        float scale = RenderConfig.SCOPE_PIP_SHADOW_SCALE == null
                ? 1.0f
                : RenderConfig.SCOPE_PIP_SHADOW_SCALE.get().floatValue();
        if (scale >= 1.0f) {
            return;
        }
        int original = cir.getReturnValue();
        // 阴影图按 2 的幂对齐更利于驱动，也避免奇怪的尺寸；至少留 256。
        int scaled = Math.max(256, Integer.highestOneBit(Math.max(1, Math.round(original * scale))));
        if (scaled >= original) {
            return;
        }
        if (!tacz$logged) {
            tacz$logged = true;
            GunMod.LOGGER.info("[TACZ Scope] Requested a {}x{} scope shadow map instead of {}x{} "
                            + "(about {}% of the texels). Actual performance depends on the shader pack and scene.",
                    scaled, scaled, original, original,
                    Math.round(100.0 * scaled * scaled / ((double) original * original)));
        }
        cir.setReturnValue(scaled);
    }
}
