package com.tacz.guns.mixin.client.iris;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.tacz.guns.GunMod;
import com.tacz.guns.compat.iris.IrisCompat;
import com.tacz.guns.compat.iris.IrisWorldPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** Choose HAND versus HAND_TRANSLUCENT from the actual Iris pass, not the material's blend flag. */
@Mixin(targets = "net.irisshaders.iris.pipeline.WorldRenderPass", remap = false)
public abstract class IrisWorldPhaseMixin {
    @Unique private static boolean tacz$warnedMissingPhaseKey;

    @WrapOperation(method = "overridePipeline(Lcom/mojang/renderpearl/frontend/FrontendRenderPipeline;)Lcom/mojang/renderpearl/frontend/FrontendRenderPipeline;",
            at = @At(value = "INVOKE", target = "Lnet/irisshaders/iris/pipeline/IrisPipelines;getPipeline(Lnet/irisshaders/iris/pipeline/IrisRenderingPipeline;Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;Lnet/irisshaders/iris/targets/WorldRenderTargets$Phase;)Lnet/irisshaders/iris/pipeline/programs/ShaderKey;"),
            require = 1)
    @Coerce
    private Object tacz$matchActualPhase(@Coerce Object iris, RenderPipeline source, @Coerce Object phase,
                                         Operation<Object> original) {
        Object key = original.call(iris, source, phase);
        boolean owned = "tacz".equals(source.getLocation().getNamespace()) && IrisCompat.ownsHandAssignment(source);
        Object selected = IrisWorldPhase.select(owned, phase, key);
        if (owned && selected == key && IrisWorldPhase.needsAdaptation(phase, key) && !tacz$warnedMissingPhaseKey) {
            tacz$warnedMissingPhaseKey = true;
            GunMod.LOGGER.warn("[TACZ Iris] No corresponding HAND key exists for {} in {}; "
                    + "this pipeline may still fail the Iris attachment-phase check.", key, phase);
        }
        return selected;
    }
}
