package com.google.common.collect;

import java.util.IdentityHashMap;
import java.util.Map;

/** Identity-only substitute: does not model Guava's weak keys or concurrent implementation. */
public final class MapMaker {
    public MapMaker weakKeys() { return this; }
    public <K, V> Map<K, V> makeMap() { return new IdentityHashMap<>(); }
}
