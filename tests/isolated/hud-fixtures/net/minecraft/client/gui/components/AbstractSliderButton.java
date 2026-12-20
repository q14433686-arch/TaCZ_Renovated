package net.minecraft.client.gui.components;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

public abstract class AbstractSliderButton extends AbstractWidget {
    protected double value;
    protected AbstractSliderButton(int x, int y, int width, int height, Component label, double value) {
        super(x, y, width, height, label);
        this.value = value;
    }
    protected abstract void applyValue();
    protected abstract void updateMessage();
    public void extractWidgetRenderState(GuiGraphicsExtractor gui, int mouseX, int mouseY, float delta) {}

    /** Directly simulates a changed thumb position; it is not real mouse/keyboard dispatch. */
    public void setTestValue(double value) {
        if (!active) return;
        this.value = Math.max(0, Math.min(1, value));
        applyValue();
        updateMessage();
    }
}
