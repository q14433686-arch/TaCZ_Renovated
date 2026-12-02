package net.minecraft.nbt;
public final class CompoundTag {
    public boolean virtualOem;
    public boolean getBooleanOr(String key, boolean fallback) { return virtualOem; }
    public void putBoolean(String key, boolean value) { virtualOem = value; }
    public java.util.Set<String> keySet() { return java.util.Set.of(); }
    public Tag get(String key) { return null; }
    public void put(String key, Tag value) { }
}
