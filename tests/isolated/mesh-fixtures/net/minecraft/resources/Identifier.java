package net.minecraft.resources;
public record Identifier(String value) {
    public static Identifier parse(String value) { return new Identifier(value); }
    public static Identifier fromNamespaceAndPath(String namespace, String path) { return new Identifier(namespace + ":" + path); }
    public String getNamespace() { return value.substring(0, value.indexOf(':')); }
    public String getPath() { return value.substring(value.indexOf(':') + 1); }
    @Override public String toString() { return value; }
}
