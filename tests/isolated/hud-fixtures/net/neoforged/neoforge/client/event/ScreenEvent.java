package net.neoforged.neoforge.client.event;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.AbstractWidget;
public class ScreenEvent {
    public static class Init {
        public static class Post {
            public Screen getScreen() { return null; }
            public void addListener(AbstractWidget widget) {}
        }
    }
}
