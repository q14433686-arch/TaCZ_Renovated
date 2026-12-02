package com.google.common.collect;
import java.util.ArrayList;
public final class Lists {
    @SafeVarargs public static <T> ArrayList<T> newArrayList(T... values) { return new ArrayList<>(java.util.List.of(values)); }
    public static <T> ArrayList<T> newArrayList(Iterable<? extends T> values) { var result = new ArrayList<T>(); values.forEach(result::add); return result; }
}
