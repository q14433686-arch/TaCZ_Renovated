package it.unimi.dsi.fastutil.ints;
public interface Int2ReferenceMap<V> extends java.util.Map<Integer, V> {
    V get(int key);
    V put(int key, V value);
}
