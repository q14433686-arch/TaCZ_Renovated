package net.minecraft.network.chat;

/** Translation keys and arguments are kept visible to the synthetic widget tests. */
public class Component {
    private final StringBuilder text;
    private Component(String value) { text = new StringBuilder(value); }
    public static Component literal(String text) { return new Component(text); }
    public static Component empty() { return new Component(""); }
    public static Component translatableWithFallback(String key, String fallback) { return new Component(fallback); }
    public static Component translatable(String key, Object... args) {
        var result = new Component(key);
        if (args.length != 0) {
            result.append("(");
            for (var arg : args) result.append(String.valueOf(arg));
            result.append(")");
        }
        return result;
    }
    public Component append(Component other) { text.append(other.text); return this; }
    public Component append(String other) { text.append(other); return this; }
    public String getString() { return text.toString(); }
    @Override public String toString() { return getString(); }
}
