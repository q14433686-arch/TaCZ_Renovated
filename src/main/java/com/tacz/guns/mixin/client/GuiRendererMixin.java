package com.tacz.guns.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.tacz.guns.util.RenderDistance;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.Mixin;

/**
 * GUI pictures-in-picture and item atlas rendering are deferred until after Screen
 * extraction. Scope the actual GUI renderer, including prepareFrame, rather than
 * assuming an open screen means the world is being drawn as GUI. Nested workbench
 * preview scopes are permitted; failures must not poison the next world frame.
 */
@Mixin(GuiRenderer.class)
public abstract class GuiRendererMixin {
    @WrapMethod(method = "render")
    private void tacz$renderGui(Operation<Void> original) {
        RenderDistance.beginGuiPhase();
        try {
            original.call();
        } finally {
            RenderDistance.endGuiPhase();
        }
    }
}
