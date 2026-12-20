package com.tacz.guns.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.tacz.guns.util.RenderDistance;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;

/**
 * The normal GUI extraction entry encloses the HUD, overlays, and NeoForge's
 * ScreenEvent Pre/Post callbacks, including a cancelled screen extraction.
 * The separately wrapped final Screen entry also covers direct Screen calls.
 */
@Mixin(Gui.class)
public abstract class GuiExtractMixin {
    @WrapMethod(method = "extractRenderState")
    private void tacz$extractGui(DeltaTracker deltaTracker, boolean shouldRenderLevel,
                                 boolean resourcesLoaded, Operation<Void> original) {
        RenderDistance.beginGuiPhase();
        try {
            original.call(deltaTracker, shouldRenderLevel, resourcesLoaded);
        } finally {
            RenderDistance.endGuiPhase();
        }
    }
}
