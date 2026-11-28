package com.mojang.serialization;
import java.util.function.Function;
/** Type-only stub; the production DataType.CODEC is exercised by the full game compile. */
public final class Codec<T> {
    public static final Codec<String> STRING = new Codec<>();
    public <U> Codec<U> xmap(Function<T, U> from, Function<U, T> to) { return new Codec<>(); }
}
