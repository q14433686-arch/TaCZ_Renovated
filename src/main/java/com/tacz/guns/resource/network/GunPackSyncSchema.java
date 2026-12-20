package com.tacz.guns.resource.network;

import com.google.gson.JsonParser;
import net.minecraft.resources.Identifier;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Wire gates for gun-pack data.
 *
 * <p>Two schemas exist and must never be conflated:</p>
 * <ul>
 *   <li><b>v1</b> — the established cache. It can only represent the pre-1.2 attachment
 *   semantics, so it is refused when it would carry extended OEM data or new data types.</li>
 *   <li><b>v2</b> — a separately negotiated chunked channel that additionally carries
 *   attachment variants and slot adapters. Only a peer that advertises the v2 channel gets it,
 *   and the receiver re-validates before installing.</li>
 * </ul>
 *
 * <p>Adding v2 deliberately does <b>not</b> relax the v1 checks: an old client must keep
 * failing fast rather than silently install a partially understood pack.</p>
 */
public final class GunPackSyncSchema {
    private static final Set<DataType> V1_TYPES = EnumSet.of(DataType.GUN_DATA, DataType.ATTACHMENT_DATA,
            DataType.AMMO_INDEX, DataType.GUN_INDEX, DataType.ATTACHMENT_INDEX, DataType.RECIPES,
            DataType.RECIPE_FILTER, DataType.ATTACHMENT_TAGS, DataType.ALLOW_ATTACHMENT_TAGS,
            DataType.BLOCK_DATA, DataType.BLOCK_INDEX);
    private static final Set<DataType> V2_ONLY_TYPES = EnumSet.of(DataType.ATTACHMENT_VARIANT_DATA,
            DataType.ATTACHMENT_VARIANT_INDEX, DataType.SLOT_ADAPTER_DATA, DataType.SLOT_ADAPTER_INDEX);

    private GunPackSyncSchema() {}

    public static boolean isV1Type(DataType type) { return V1_TYPES.contains(type); }

    public static boolean isV2Type(DataType type) { return V1_TYPES.contains(type) || V2_ONLY_TYPES.contains(type); }

    public static boolean hasExtendedData(Map<DataType, Map<Identifier, String>> cache) {
        for (var type : cache.entrySet()) {
            if (V2_ONLY_TYPES.contains(type.getKey()) && !type.getValue().isEmpty()) return true;
        }
        return false;
    }

    /**
     * Whether v1 can carry this cache unchanged.
     *
     * <p>The builtin-attachment form is checked too: the array/object OEM forms cannot be
     * expressed to a pre-1.2 peer, so preparing a v1 snapshot for it must fail rather than
     * silently drop or garble those fields.</p>
     */
    public static boolean supportsV1(Map<DataType, Map<Identifier, String>> cache) {
        for (var type : cache.entrySet()) {
            if (!V1_TYPES.contains(type.getKey()) && !type.getValue().isEmpty()) return false;
        }
        return hasLegacyAttachmentShape(cache);
    }

    /** Full schema: every known type is allowed, including variants and slot adapters. */
    public static boolean supportsV2(Map<DataType, Map<Identifier, String>> cache) {
        for (var type : cache.entrySet()) {
            if (!contains(type.getKey()) && !type.getValue().isEmpty()) return false;
        }
        return true;
    }

    /** The v1-compatible subset of a cache, used when sending to an old peer. */
    public static Map<DataType, Map<Identifier, String>> v1Subset(Map<DataType, Map<Identifier, String>> cache) {
        var subset = new java.util.EnumMap<DataType, Map<Identifier, String>>(DataType.class);
        cache.forEach((type, entries) -> {
            if (V1_TYPES.contains(type)) subset.put(type, Map.copyOf(entries));
        });
        return Map.copyOf(subset);
    }

    private static boolean contains(DataType type) {
        for (DataType known : DataType.values()) {
            if (known == type) return true;
        }
        return false;
    }

    /**
     * The pre-1.2 display form only: one string id per slot.
     *
     * <p>Deliberately strict. This build's own serializer also accepts the array and object
     * (OEM option) forms, but those were introduced alongside the negotiated schema; a peer
     * that only speaks v1 would silently mis-parse them, so they must not travel on v1 even if
     * this build could read them.</p>
     */
    private static boolean hasLegacyAttachmentShape(Map<DataType, Map<Identifier, String>> cache) {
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
