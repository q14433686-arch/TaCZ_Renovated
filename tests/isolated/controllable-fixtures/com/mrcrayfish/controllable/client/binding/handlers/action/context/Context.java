package com.mrcrayfish.controllable.client.binding.handlers.action.context;
import com.mrcrayfish.controllable.Controllable;
import com.mrcrayfish.controllable.client.input.Controller;
public final class Context {
    public Controller controller() { return Controllable.getController(); }
}
