package net.minecraft.resources;
import java.util.Objects;
public final class Identifier {
    private final String namespace, path;
    private Identifier(String namespace, String path) { this.namespace = namespace; this.path = path; }
    public static Identifier fromNamespaceAndPath(String namespace, String path) { return new Identifier(namespace, path); }
    public static Identifier parse(String value) {
        Identifier result = tryParse(value);
        if (result == null) throw new IllegalArgumentException(value);
        return result;
    }
    public static Identifier tryParse(String value) {
        String[] pieces = value.split(":", -1);
        String ns = pieces.length == 1 ? "minecraft" : pieces[0];
        String path = pieces.length == 1 ? pieces[0] : pieces[1];
        if (pieces.length > 2 || !ns.matches("[a-z0-9_.-]+") || !path.matches("[a-z0-9_./-]+")) return null;
        return new Identifier(ns, path);
    }
    public String getNamespace() { return namespace; }
    public String getPath() { return path; }
    public Identifier withPath(String newPath) { return new Identifier(namespace, newPath); }
    @Override public String toString() { return namespace + ":" + path; }
    @Override public boolean equals(Object obj) { return obj instanceof Identifier other && namespace.equals(other.namespace) && path.equals(other.path); }
    @Override public int hashCode() { return Objects.hash(namespace, path); }
}
