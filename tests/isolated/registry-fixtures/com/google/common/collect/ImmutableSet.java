package com.google.common.collect;
import java.util.Collection;
import java.util.Set;
public final class ImmutableSet {
    public static <T> Set<T> copyOf(Collection<? extends T> values) { return Set.copyOf(values); }
}
