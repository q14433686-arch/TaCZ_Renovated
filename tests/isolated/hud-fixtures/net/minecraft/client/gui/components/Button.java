package net.minecraft.client.gui.components;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import java.util.function.Supplier;

/** Rebuildable callback substitute; press() is a test helper, not an input event. */
public class Button extends AbstractWidget {
    @FunctionalInterface public interface OnPress { void onPress(Button button); }
    @FunctionalInterface public interface CreateNarration { Component create(Supplier<Component> fallback); }
    protected static final CreateNarration DEFAULT_NARRATION = Supplier::get;
    private final OnPress press;

    protected Button(int x, int y, int width, int height, Component label, OnPress press, CreateNarration narration) {
        super(x, y, width, height, label);
        this.press = press;
    }
    protected void extractContents(GuiGraphicsExtractor gui, int x, int y, float delta) {}
    public void press() { if (active) press.onPress(this); }
    public static Builder builder(Component label, OnPress press) { return new Builder(label, press); }

    public static class Builder {
        private final Component label;
        private final OnPress press;
        private int x, y, width, height;
        Builder(Component label, OnPress press) { this.label = label; this.press = press; }
        public Builder bounds(int x, int y, int width, int height) {
            this.x = x; this.y = y; this.width = width; this.height = height;
            return this;
        }
        public Button build() { return new Button(x, y, width, height, label, press, DEFAULT_NARRATION); }
    }
}
