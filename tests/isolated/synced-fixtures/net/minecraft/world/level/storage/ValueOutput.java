package net.minecraft.world.level.storage;
import com.mojang.serialization.Codec;
public interface ValueOutput { <T> void store(String name, Codec<T> codec, T value); }
