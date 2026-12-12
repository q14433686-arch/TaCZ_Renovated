package com.mrcrayfish.controllable.client.binding.handlers;
import com.mrcrayfish.controllable.client.binding.ButtonBinding;
import com.mrcrayfish.controllable.client.binding.handlers.action.context.Context;
import java.util.Optional;
import java.util.function.Function;
public final class OnPressAndReleaseHandler extends ButtonHandler {
    private final Function<Context, Optional<Runnable>> pressed;
    private final Function<Context, Boolean> released;
    private OnPressAndReleaseHandler(Function<Context, Optional<Runnable>> pressed, Function<Context, Boolean> released) {
        this.pressed = pressed; this.released = released;
    }
    public static OnPressAndReleaseHandler create(Function<Context, Optional<Runnable>> pressed, Function<Context, Boolean> released) {
        return new OnPressAndReleaseHandler(pressed, released);
    }
    public boolean press() { var action = pressed.apply(new Context()); action.ifPresent(Runnable::run); return action.isPresent(); }
    // Model upstream InputHandler: create action, then set the state, then run the action.
    public boolean acceptedPress(ButtonBinding binding) {
        var action = pressed.apply(new Context());
        if (action.isEmpty()) return false;
        ButtonBinding.setButtonState(binding, true);
        action.get().run();
        return true;
    }
    public boolean release() { return released.apply(new Context()); }
}
