package net.minecraft.resources;
public record Identifier(String value) {
 public static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf,Identifier> STREAM_CODEC=new net.minecraft.network.codec.StreamCodec<>(){};
 public static Identifier parse(String value) { return new Identifier(value); }
 public static Identifier fromNamespaceAndPath(String namespace,String path) { return new Identifier(namespace+":"+path); }
}
