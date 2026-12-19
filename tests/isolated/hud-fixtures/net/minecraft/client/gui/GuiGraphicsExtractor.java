package net.minecraft.client.gui;
import java.util.ArrayList;
import java.util.List;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/** Records axis-aligned fills and submitted states, without rasterization or a GPU. */
public class GuiGraphicsExtractor {
    public record Rect(float left, float top, float right, float bottom, int color) {}
    private final Matrix3x2fStack pose = new Matrix3x2fStack();
    public final List<Rect> fills = new ArrayList<>();
    public final List<String> texts = new ArrayList<>();
    public int blits;
    public final List<GuiElementRenderState> submitted = new ArrayList<>();
    public ScreenRectangle scissor;
    public Matrix3x2fStack pose() { return pose; }
    public ScreenRectangle peekScissorStack() { return scissor; }
    public void submitGuiElementRenderState(GuiElementRenderState state) { submitted.add(state); }
    public void fill(int x1, int y1, int x2, int y2, int color) {
        fills.add(new Rect(pose.x(x1), pose.y(y1), pose.x(x2), pose.y(y2), color));
    }
    public void outline(int x, int y, int width, int height, int color) {}
    public void text(Font font, String text, int x, int y, int color, boolean shadow) { texts.add(text); }
    public void text(Font font, Component text, int x, int y, int color, boolean shadow) { texts.add(text.getString()); }
    public void text(Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) { texts.add(text.text()); }
    public void centeredText(Font font, String text, int x, int y, int color) { texts.add(text); }
    public void centeredText(Font font, Component text, int x, int y, int color) { texts.add(text.getString()); }
    public void blit(RenderPipeline pipeline, Identifier texture, int x, int y, int u, int v, int w, int h,
                     int uw, int vh, int tw, int th, int color) { blits++; }
}
