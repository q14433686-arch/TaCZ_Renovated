package net.minecraft.client.gui.screens;
import net.minecraft.client.gui.GuiGraphicsExtractor;
/** Virtual-dispatch shape only, not a Minecraft screen. */
public class Screen {
    public final void extractRenderStateWithTooltipAndSubtitles(GuiGraphicsExtractor graphics) {
        extractRenderState(graphics);
    }
    public void extractRenderState(GuiGraphicsExtractor graphics) {}
}
