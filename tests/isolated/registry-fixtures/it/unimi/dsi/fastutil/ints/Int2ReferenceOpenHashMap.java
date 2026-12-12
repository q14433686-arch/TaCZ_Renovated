package it.unimi.dsi.fastutil.ints;
public class Int2ReferenceOpenHashMap<V> extends java.util.HashMap<Integer, V> implements Int2ReferenceMap<V> {
    public V get(int key) { return super.get(key); }
    public V put(int key, V value) { return super.put(key, value); }
}
