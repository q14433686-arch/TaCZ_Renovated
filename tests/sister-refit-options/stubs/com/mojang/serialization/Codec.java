package com.mojang.serialization;

import java.util.function.Function;

/** Type-only stub; only DataType's declaration is compiled here. */
public final class Codec<T> {
    public static final Codec<String> STRING = new Codec<>();

    public <U> Codec<U> xmap(Function<T, U> from, Function<U, T> to) {
        return new Codec<>();
    }
}
