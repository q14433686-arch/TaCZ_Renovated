package net.minecraft.client.gui.screens;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

/** Minimal rebuildable widget tree; no input events, layout, font shaping or graphics backend. */
public class Screen {
    protected final Minecraft minecraft = Minecraft.getInstance();
    protected final Font font = minecraft.font;
    protected final Component title;
    public int width, height;
    private final List<AbstractWidget> widgets = new ArrayList<>();
    protected Screen(Component title) { this.title = title; }
    public final void init(int width, int height) { this.width = width; this.height = height; rebuildWidgets(); }
    protected void init() {}
    protected void rebuildWidgets() { widgets.clear(); init(); }
    protected <T extends AbstractWidget> T addRenderableWidget(T widget) { widgets.add(widget); return widget; }
    public List<AbstractWidget> widgets() { return List.copyOf(widgets); }
    public void tick() {}
    public void onClose() {}
    public void extractBackground(GuiGraphicsExtractor gui) {}
    public void extractBackground(GuiGraphicsExtractor gui, int x, int y, float delta) {}
    public void extractRenderState(GuiGraphicsExtractor gui) {}
}
