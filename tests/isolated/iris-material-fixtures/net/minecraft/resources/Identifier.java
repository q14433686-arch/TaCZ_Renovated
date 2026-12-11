package net.minecraft.resources;
public record Identifier(String namespace, String path) {
    public static Identifier fromNamespaceAndPath(String namespace, String path) { return new Identifier(namespace, path); }
    public static Identifier parse(String value) {
        String[] parts = value.split(":", 2);
        return new Identifier(parts[0], parts[1]);
    }
    public String getNamespace() { return namespace; }
    @Override public String toString() { return namespace + ":" + path; }
}
