package net.minecraft.network.codec;
import java.util.function.*;
public interface StreamCodec<B,V> {
 static <B,V> StreamCodec<B,V> unit(V value) { return new StreamCodec<>() {}; }
 static <B,V,A> StreamCodec<B,V> composite(StreamCodec<? super B,A> codec, Function<V,A> getter, Function<A,V> construct) { return new StreamCodec<>() {}; }
 static <B,V,A,C> StreamCodec<B,V> composite(StreamCodec<? super B,A> a, Function<V,A> getA, StreamCodec<? super B,C> c, Function<V,C> getC, BiFunction<A,C,V> construct) { return new StreamCodec<>() {}; }
 static <B,V> StreamCodec<B,V> ofMember(BiConsumer<V,B> write, Function<B,V> read) { return new StreamCodec<>() {}; }
}
