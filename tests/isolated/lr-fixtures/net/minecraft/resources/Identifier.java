package net.minecraft.resources;
public record Identifier(String namespace, String path) {
 public static Identifier fromNamespaceAndPath(String namespace,String path) { return new Identifier(namespace,path); }
 public static Identifier tryParse(String s) { int i=s.indexOf(':'); return new Identifier(s.substring(0,i),s.substring(i+1)); }
 public String getPath() { return path; }
 public String toString() { return namespace+":"+path; }
}
