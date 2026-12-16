package com.tacz.guns.util;
import java.util.*; import java.util.function.*;
public final class BufMapCodec {
 public static <B,K,V> Map<K,V> readMap(B buf,Function<B,K> keys,Function<B,V> values) { return Map.of(); }
 public static <B,K,V> void writeMap(B buf,Map<K,V> entries,BiConsumer<B,K> keys,BiConsumer<B,V> values) {}
}
