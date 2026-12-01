package com.tacz.guns.resource.network;

import com.google.gson.JsonParser;
import net.minecraft.resources.Identifier;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** Prevent an older schema from silently receiving 1.2 attachment data it cannot represent. */
public final class GunPackSyncSchema {
    private static final Set<DataType> V1_TYPES = EnumSet.of(DataType.GUN_DATA, DataType.ATTACHMENT_DATA,
            DataType.AMMO_INDEX, DataType.GUN_INDEX, DataType.ATTACHMENT_INDEX, DataType.RECIPES,
            DataType.RECIPE_FILTER, DataType.ATTACHMENT_TAGS, DataType.ALLOW_ATTACHMENT_TAGS,
            DataType.BLOCK_DATA, DataType.BLOCK_INDEX);

    private GunPackSyncSchema() {}

    public static boolean isV1Type(DataType type) { return V1_TYPES.contains(type); }

    public static boolean supportsV1(Map<DataType, Map<Identifier, String>> cache) {
        for (var type : cache.entrySet()) {
            if (!V1_TYPES.contains(type.getKey()) && !type.getValue().isEmpty()) return false;
        }
        for (String json : cache.getOrDefault(DataType.GUN_DATA, Map.of()).values()) {
            // Parse the key instead of searching raw text: JSON permits escaped characters in names.
            try {
                var root = JsonParser.parseString(json);
                if (!root.isJsonObject()) return false;
                var options = root.getAsJsonObject().get("builtin_attachments");
                if (options != null && !options.isJsonObject()) return false;
                if (options != null) {
                    for (var entry : options.getAsJsonObject().entrySet()) {
                        var value = entry.getValue();
                        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) return false;
                    }
                }
            } catch (RuntimeException e) {
                return false;
            }
        }
        return true;
    }
}
