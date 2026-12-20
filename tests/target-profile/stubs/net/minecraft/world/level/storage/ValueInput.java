package net.minecraft.world.level.storage;

import com.mojang.serialization.Codec;
import java.util.Optional;

public interface ValueInput {
    Optional<String> getString(String key);
    <T> Optional<T> read(String key, Codec<T> codec);
    Optional<ValueInput> child(String key);
    Optional<int[]> getIntArray(String key);
}
