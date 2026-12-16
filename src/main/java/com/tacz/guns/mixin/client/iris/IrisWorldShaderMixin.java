package com.tacz.guns.mixin.client.iris;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tacz.guns.GunMod;
import com.tacz.guns.compat.iris.IrisScopeMaskState;
import com.tacz.guns.compat.iris.IrisWorldScopeSource;
import com.tacz.guns.compat.iris.IrisWorldShaderScopeMask;
import com.tacz.guns.config.client.RenderConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.Map;

/** Iris 1.12 only. Source patch and sampler registration are paired in this one mixin. */
@Mixin(targets = "net.irisshaders.iris.pipeline.programs.ExtendedShader", remap = false)
public abstract class IrisWorldShaderMixin {
    @Unique private IrisWorldShaderScopeMask.Binding tacz$scopeBinding;
    @Unique private static boolean tacz$loggedPatch;
    @Unique private static boolean tacz$loggedUnpatchable;

    @ModifyArg(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/irisshaders/iris/pipeline/transform/WorldShaderTransformer;patchMatrices(Ljava/util/Map;Z)Ljava/util/Map;"),
            index = 0, require = 1)
    @SuppressWarnings({"rawtypes", "unchecked"})
    private Map tacz$patchWorldFragment(Map sources) {
        String name = IrisWorldShaderScopeMask.programName(this);
        RenderConfig.IrisScopeMaskInjection policy = IrisScopeMaskState.injectionPolicy();
        boolean all = policy == RenderConfig.IrisScopeMaskInjection.ALL;
        boolean enabled = policy != RenderConfig.IrisScopeMaskInjection.OFF;
        Map patched = IrisWorldScopeSource.patch(sources, name, all, enabled);
        if (patched == sources) {
            if (IrisWorldScopeSource.eligible(name, all, enabled) && !tacz$loggedUnpatchable) {
                tacz$loggedUnpatchable = true;
                GunMod.LOGGER.warn("[TACZ Iris] WorldShader {} had no unambiguous patchable fragment; "
                        + "scope clipping is unavailable for it.", name);
            }
            return sources;
        }
        IrisWorldShaderScopeMask.Binding binding = IrisWorldShaderScopeMask.prepare(this);
        if (binding == null) return sources;
        tacz$scopeBinding = binding;
        if (!tacz$loggedPatch) {
            tacz$loggedPatch = true;
            GunMod.LOGGER.info("[TACZ Iris] WorldShader scope source hook active (first program: {}).", name);
        }
        return patched;
    }

    @WrapOperation(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/irisshaders/iris/samplers/ProgramSamplers;finish()V"), require = 1)
    private void tacz$registerBeforeFinish(@Coerce Object samplers, Operation<Void> original) {
        if (tacz$scopeBinding != null) tacz$scopeBinding.register(samplers);
        original.call(samplers);
    }
}
