package com.tacz.guns.util;
import com.google.gson.JsonElement;
/** NBT parsing in this harness is deliberately limited to JSON objects. */
public final class CraftingHelper {
    public static JsonElement getNBT(JsonElement element) {
        if (!element.isJsonObject()) throw new IllegalArgumentException("test stub only accepts object NBT");
        return element.deepCopy();
    }
}
