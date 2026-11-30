package net.minecraft.network.codec; import java.util.function.*;
public interface StreamCodec<B,V> {
 interface TriFunction<A,C,D,V>{V apply(A a,C c,D d);}
 static <B,V,A,C> StreamCodec<B,V> composite(StreamCodec<? super B,A> ca,Function<V,A> ga,StreamCodec<? super B,C> cc,Function<V,C> gc,BiFunction<A,C,V> ctor){return new StreamCodec<>(){};}
 static <B,V,A,C,D> StreamCodec<B,V> composite(StreamCodec<? super B,A> ca,Function<V,A> ga,StreamCodec<? super B,C> cc,Function<V,C> gc,StreamCodec<? super B,D> cd,Function<V,D> gd,TriFunction<A,C,D,V> ctor){return new StreamCodec<>(){};}
}
