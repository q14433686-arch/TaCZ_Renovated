package com.mrcrayfish.controllable.client;
import com.mrcrayfish.controllable.client.binding.ButtonBinding;
/** Simulated upstream active radial binding; does not model its event queue. */
public final class InputHandler {
    public ButtonBinding activeVirtualBinding;
    public ButtonBinding getActiveVirtualBinding() { return activeVirtualBinding; }
}
