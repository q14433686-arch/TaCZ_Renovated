package net.minecraft.network.codec;
import java.util.function.BiConsumer;
import java.util.function.Function;
public interface StreamCodec<B, T> {
    static <B, T> StreamCodec<B, T> of(BiConsumer<B, T> encoder, Function<B, T> decoder) { return new StreamCodec<>() { }; }
}
