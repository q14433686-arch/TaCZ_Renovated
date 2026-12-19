package net.minecraft.client;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
public final class Minecraft {
    private static final Minecraft INSTANCE = new Minecraft();
    public static Minecraft getInstance() { return INSTANCE; }
    public Player player;
    public final Font font = new Font();
    public final Gui gui = new Gui();
    public final Window window = new Window();
    public final Keyboard keyboardHandler = new Keyboard();
    public Window getWindow() { return window; }
    public static final class Player {
        public ItemStack held = new ItemStack(new Item());
        public ItemStack getMainHandItem() { return held; }
    }
    public static final class Gui {
        private Screen screen;
        public Screen screen() { return screen; }
        public void setScreen(Screen screen) { this.screen = screen; }
    }
    public static final class Keyboard {
        private String clipboard = "";
        public void setClipboard(String text) { clipboard = text; }
        public String getClipboard() { return clipboard; }
    }
    public static final class Window {
        public int height = 1080;
        public double scale = 1;
        public int getHeight() { return height; }
        public double getGuiScale() { return scale; }
    }
}
