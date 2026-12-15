package net.minecraft.nbt;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/** Minimal 26.2-style CompoundTag: optional typed reads, no implicit "missing = default". */
public final class CompoundTag {
    private final Map<String, Object> values = new LinkedHashMap<>();

    public CompoundTag putString(String key, String value) {
        if (value == null) values.remove(key);
        else values.put(key, value);
        return this;
    }

    public CompoundTag put(String key, CompoundTag value) {
        if (value == null) values.remove(key);
        else values.put(key, value);
        return this;
    }

    public Optional<String> getString(String key) {
        return values.get(key) instanceof String text ? Optional.of(text) : Optional.empty();
    }

    public Optional<CompoundTag> getCompound(String key) {
        return values.get(key) instanceof CompoundTag tag ? Optional.of(tag) : Optional.empty();
    }

    public CompoundTag getCompoundOrEmpty(String key) {
        return getCompound(key).orElseGet(CompoundTag::new);
    }

    public void remove(String key) {
        values.remove(key);
    }

    public boolean isEmpty() {
        return values.isEmpty();
    }

    public boolean contains(String key) {
        return values.containsKey(key);
    }

    public CompoundTag copy() {
        CompoundTag copy = new CompoundTag();
        values.forEach((key, value) -> copy.values.put(key, value instanceof CompoundTag tag ? tag.copy() : value));
        return copy;
    }
}
