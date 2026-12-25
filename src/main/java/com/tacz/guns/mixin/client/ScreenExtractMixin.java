package com.tacz.guns.mixin.client;

import cn.sh1rocu.tacz.compat.meshloader.render.ScreenRenderTracker;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Scope the final screen entry point, not the overridable base implementation.
 * A subclass can call {@code super.extractRenderState} only in the middle of its own
 * extraction (or not at all), so HEAD/RETURN injections into the base implementation
 * do not surround the virtual call. The final entry point also covers the screen's
 * background and deferred elements. NeoForge's outer Pre/Post events are covered by
 * GuiExtractMixin on the normal entry path. Deferred drawing is scoped separately.
 */
@Mixin(Screen.class)
public abstract class ScreenExtractMixin {
    @WrapMethod(method = "extractRenderStateWithTooltipAndSubtitles")
    private void tacz$screenExtract(GuiGraphicsExtractor graphics, Operation<Void> original) {
        // 26.4 (NeoForge 26.4.0.34-beta, vanilla Screen): the method takes only the graphics extractor.
        ScreenRenderTracker.beginExtract();
        try {
            original.call(graphics);
        } finally {
            ScreenRenderTracker.endExtract();
        }
    }
}
