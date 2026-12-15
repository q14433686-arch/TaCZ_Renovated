package net.minecraft.nbt;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
/** This test stub does not parse or encode real NBT. */
public final class NbtOps {
    public static final NbtOps INSTANCE = new NbtOps();
    public JsonElement convertTo(JsonOps ops, JsonElement tag) { return tag.deepCopy(); }
}
