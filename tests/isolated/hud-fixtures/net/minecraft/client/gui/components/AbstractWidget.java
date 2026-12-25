package net.minecraft.client.gui.components;

import net.minecraft.network.chat.Component;

/** Minimal widget geometry and label state; no event routing or font layout. */
public class AbstractWidget {
    public boolean active = true;
    private final int x, y, width, height;
    private Component message;

    protected AbstractWidget(int x, int y, int width, int height, Component message) {
        this.x = x; this.y = y; this.width = width; this.height = height; this.message = message;
    }

    public void setTooltip(Tooltip tooltip) {}
    public Component getMessage() { return message; }
    public void setMessage(Component message) { this.message = message; }
    public int getX() { return x; }
    public int getY() { return y; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public boolean isHoveredOrFocused() { return false; }
    public boolean isHovered() { return false; }
    public boolean isFocused() { return false; }
}
