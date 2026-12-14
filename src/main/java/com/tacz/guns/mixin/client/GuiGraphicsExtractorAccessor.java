package com.tacz.guns.mixin.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** 26.2 把 scissor 栈与 GUI 渲染状态收进 GuiGraphicsExtractor 的私有字段，自定义 GUI 网格需要读它们。 */
@Mixin(GuiGraphicsExtractor.class)
public interface GuiGraphicsExtractorAccessor {
    @Accessor("scissorStack")
    GuiGraphicsExtractor.ScissorStack tacz$getScissorStack();

    @Accessor("guiRenderState")
    GuiRenderState tacz$getGuiRenderState();
}
