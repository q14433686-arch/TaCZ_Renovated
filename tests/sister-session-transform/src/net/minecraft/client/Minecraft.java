package net.minecraft.client;
import net.minecraft.client.gui.screens.Screen;
/** Exact target descriptors with an observable nested-tick boundary, not the real game class. */
public class Minecraft {
    public int stage;
    public void disconnect(Screen screen, boolean transferring, boolean stopSounds) {
        if (stage != 1) throw new AssertionError("disconnect ran before teardown hook");
        stage = 2;
    }
    public void clearClientLevel(Screen screen) {
        if (stage != 1) throw new AssertionError("clearClientLevel ran before teardown hook");
        stage = 3;
    }
}
