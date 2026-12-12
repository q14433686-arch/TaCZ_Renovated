package com.mrcrayfish.controllable;
import com.mrcrayfish.controllable.client.binding.BindingRegistry;
import com.mrcrayfish.controllable.client.input.Controller;
public final class Controllable {
    public static final BindingRegistry REGISTRY = new BindingRegistry();
    public static final com.mrcrayfish.controllable.client.InputHandler INPUT_HANDLER = new com.mrcrayfish.controllable.client.InputHandler();
    public static Controller controller;
    public static BindingRegistry getBindingRegistry() { return REGISTRY; }
    public static com.mrcrayfish.controllable.client.InputHandler getInputHandler() { return INPUT_HANDLER; }
    public static Controller getController() { return controller; }
}
