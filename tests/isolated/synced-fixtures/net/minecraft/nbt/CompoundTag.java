package net.minecraft.nbt;
import java.util.LinkedHashMap;
import java.util.Map;
/** In-memory NBT-shaped fixture; no real codec or binary encoding. */
public final class CompoundTag implements Tag {
    public static final com.mojang.serialization.Codec<CompoundTag> CODEC = new com.mojang.serialization.Codec<>() { };
    private final Map<String, Tag> values = new LinkedHashMap<>();
    public void putString(String key, String value) { put(key, StringTag.valueOf(value)); }
    public Tag put(String key, Tag value) { return values.put(key, value); }
    public Tag get(String key) { return values.get(key); }
    public boolean contains(String key) { return values.containsKey(key); }
    public String getStringOr(String key, String otherwise) {
        return values.get(key) instanceof StringTag s ? s.value() : otherwise;
    }
    public ListTag getListOrEmpty(String key) {
        return values.get(key) instanceof ListTag list ? list : new ListTag();
    }
}
