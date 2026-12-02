package net.minecraft.nbt;

/** Only the virtual OEM boolean needed by the refit fixture. */
public class CompoundTag {
    public boolean virtualOem;
    public boolean getBooleanOr(String key, boolean fallback) { return virtualOem; }
    public void putBoolean(String key, boolean value) { virtualOem = value; }
}
