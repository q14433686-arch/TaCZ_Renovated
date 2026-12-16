package com.mojang.serialization.codecs;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Holder;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Function;

/** Minimal generic API shape only; does not implement encoding or decoding. */
public final class RecordCodecBuilder {
    public static <T> MapCodec<T> mapCodec(Function<Instance<T>, MapCodec<T>> builder) {
        return builder.apply(new Instance<>());
    }
    public static final class Instance<T> {}
    public static final class Group<T> {
        public MapCodec<T> apply(Instance<T> instance, BiFunction<Optional<Holder<LootItemCondition>>, Integer, T> factory) {
            return new MapCodec<>();
        }
    }
}
