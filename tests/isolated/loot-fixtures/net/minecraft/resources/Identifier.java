package net.minecraft.resources;
public record Identifier(String id) {
    public static Identifier parse(String id) { return new Identifier(id); }
    public static Identifier fromNamespaceAndPath(String namespace, String path) { return new Identifier(namespace + ":" + path); }
}
