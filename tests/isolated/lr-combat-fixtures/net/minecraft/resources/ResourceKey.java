package net.minecraft.resources;
public record ResourceKey<T>(Identifier id) {
 public static <T> ResourceKey<T> create(Object registry,Identifier id){return new ResourceKey<>(id);}
}
