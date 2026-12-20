package net.minecraft.client.gui;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
public class Font {
    public final int lineHeight = 9;
    public int width(Component text) { return text.getString().length(); }
    public String plainSubstrByWidth(String text, int width) { return text.substring(0, Math.min(text.length(), width)); }
    public List<FormattedCharSequence> split(Component text, int width) { return List.of(new FormattedCharSequence(text.getString())); }
}
