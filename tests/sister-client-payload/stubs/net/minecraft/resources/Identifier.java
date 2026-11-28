package net.minecraft.resources;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
public record Identifier(String name) {
 public static final StreamCodec<FriendlyByteBuf,Identifier> STREAM_CODEC = new StreamCodec<>() {};
 public static Identifier fromNamespaceAndPath(String ns, String path) { return new Identifier(ns + ":" + path); }
 public static Identifier tryParse(String value) { return value.contains(":") ? new Identifier(value) : null; }
 @Override public String toString() { return name; }
}
