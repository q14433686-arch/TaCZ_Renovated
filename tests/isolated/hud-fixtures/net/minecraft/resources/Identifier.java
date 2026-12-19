package net.minecraft.resources;
public record Identifier(String namespace, String path) {
    public static Identifier tryParse(String value) {
        if (value == null || !value.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")) return null;
        int separator = value.indexOf(':');
        return new Identifier(value.substring(0, separator), value.substring(separator + 1));
    }
    public static Identifier parse(String value) {
        Identifier parsed = tryParse(value);
        if (parsed == null) throw new IllegalArgumentException("Invalid fixture identifier: " + value);
        return parsed;
    }
    public static Identifier fromNamespaceAndPath(String namespace, String path) { return new Identifier(namespace, path); }
    @Override public String toString() { return namespace + ":" + path; }
}
