package net.minecraft.client;
import net.minecraft.client.renderer.texture.TextureManager;
public final class Minecraft {
    private static final Minecraft INSTANCE = new Minecraft();
    private final Window window = new Window();
    private final TextureManager textures = new TextureManager();
    public static Minecraft getInstance() { return INSTANCE; }
    public Window getWindow() { return window; }
    public TextureManager getTextureManager() { return textures; }
    public static final class Window {
        public int width = 800, height = 600;
        public int getWidth() { return width; }
        public int getHeight() { return height; }
    }
}
