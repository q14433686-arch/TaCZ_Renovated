package com.google.common.collect;
import java.util.EnumMap;
public final class Maps {
    public static <K extends Enum<K>, V> EnumMap<K,V> newEnumMap(Class<K> type) { return new EnumMap<>(type); }
}
