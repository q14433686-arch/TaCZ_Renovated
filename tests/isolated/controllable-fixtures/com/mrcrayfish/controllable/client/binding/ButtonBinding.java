package com.mrcrayfish.controllable.client.binding;
import com.mrcrayfish.controllable.client.binding.context.BindingContext;
import com.mrcrayfish.controllable.client.binding.handlers.ButtonHandler;
public final class ButtonBinding {
    public int button;
    private boolean pressed;
    public final String name, category;
    public final BindingContext context;
    public final ButtonHandler handler;
    public ButtonBinding(int button, String name, String category, BindingContext context, ButtonHandler handler) {
        this.button = button; this.name = name; this.category = category; this.context = context; this.handler = handler;
    }
    public boolean isUnbound() { return button == -1; }
    public int getButton() { return button; }
    public boolean isButtonDown() { return pressed; }
    public void resetPressedState() { pressed = false; }
    public static void setButtonState(ButtonBinding binding, boolean pressed) { binding.pressed = pressed; }
}
