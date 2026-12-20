package net.minecraft.client.gui.components;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import java.util.function.Consumer;
public class EditBox extends AbstractWidget {
    private String value = "";
    private Consumer<String> responder = s -> {};
    public EditBox(Font font, int x, int y, int width, int height, Component message) { super(x, y, width, height, message); }
    public void setMaxLength(int max) {}
    public void setHint(Component hint) {}
    public void setEditable(boolean enabled) {}
    public void setTextColor(int color) {}
    public void setValue(String value) { this.value = value; responder.accept(value); }
    public String getValue() { return value; }
    public void setResponder(Consumer<String> responder) { this.responder = responder; }
}
