package com.tacz.guns.resource.convert;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;

/** No data-fixer or registry conversion runs in this fixture. */
public class LegacyItemStackUpgrader {
    public static final int TARGET_DATA_VERSION = 0;
    public LegacyItemStackUpgrader(HolderLookup.Provider provider) {}
    public Object ops() { return new Object(); }
    public JsonObject upgrade(JsonObject json, PackConversionPlan plan, String path) { return json; }
    public JsonObject upgradeComponents(String id, JsonElement json, PackConversionPlan plan, String path) { return new JsonObject(); }
    public static CompoundTag readNbt(JsonElement json) { return new CompoundTag(); }
}
