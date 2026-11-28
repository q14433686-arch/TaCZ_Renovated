package net.minecraft.network.chat;
public final class Component {
    private final String text;
    private Component(String text) { this.text = text; }
    public static Component literal(String text) { return new Component(text); }
    public static Component translatable(String text, Object... args) { return new Component(text); }
    public String getString() { return text; }
}
