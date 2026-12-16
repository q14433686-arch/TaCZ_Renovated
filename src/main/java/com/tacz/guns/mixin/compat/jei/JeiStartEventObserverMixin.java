package com.tacz.guns.mixin.compat.jei;

import com.tacz.guns.client.compat.RecipeViewerReloadBridge;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Capture JEI NeoForge's own lifecycle listener, without synthesizing a recipe-sync event. */
@Pseudo
@Mixin(targets = "mezz.jei.neoforge.startup.StartEventObserver", remap = false)
public abstract class JeiStartEventObserverMixin {
    @Inject(method = "<init>", at = @At("RETURN"), require = 0, remap = false)
    private void tacz$captureReloadListener(CallbackInfo ci) {
        if ((Object) this instanceof ResourceManagerReloadListener listener) {
            RecipeViewerReloadBridge.setJeiReloadListener(listener);
        }
    }
}
