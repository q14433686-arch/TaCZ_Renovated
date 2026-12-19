package net.minecraft.client.gui.screens;
import net.minecraft.network.chat.Component;
public class PauseScreen extends Screen {
    public PauseScreen() { super(Component.literal("pause")); }
    public boolean showsPauseMenu() { return true; }
}
