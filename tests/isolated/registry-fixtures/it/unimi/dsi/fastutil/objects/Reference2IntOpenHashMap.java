package it.unimi.dsi.fastutil.objects;
public class Reference2IntOpenHashMap<K> extends java.util.IdentityHashMap<K, Integer> implements Reference2IntMap<K> {
    public int getInt(Object key) { return getOrDefault(key, 0); }
}
