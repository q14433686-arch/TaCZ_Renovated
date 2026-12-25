package net.minecraft.client.renderer.state.gui;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
public interface GuiElementRenderState {
    void buildVertices(VertexConsumer vertices);
    net.minecraft.client.gui.GuiPipeline pipeline();
    TextureSetup textureSetup();
    ScreenRectangle bounds();
    ScreenRectangle scissorArea();
}
