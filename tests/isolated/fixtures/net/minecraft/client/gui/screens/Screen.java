package net.minecraft.client.gui.screens;
import net.minecraft.client.gui.GuiGraphicsExtractor;
/** Virtual-dispatch shape only, not a Minecraft screen. */
public class Screen {
    public final void extractRenderStateWithTooltipAndSubtitles(GuiGraphicsExtractor graphics, int x, int y, float delta) {
        extractRenderState(graphics, x, y, delta);
    }
    public void extractRenderState(GuiGraphicsExtractor graphics, int x, int y, float delta) {}
}
