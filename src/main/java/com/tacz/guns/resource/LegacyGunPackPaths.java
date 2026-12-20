package com.tacz.guns.resource;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

/** Non-recipe vanilla data directories renamed since the older gun-pack format. */
public final class LegacyGunPackPaths {
    private static final Map<String, String> OLD_TO_CURRENT = Map.of(
            "loot_tables", "loot_table",
            "advancements", "advancement",
            "tags/blocks", "tags/block",
            "tags/items", "tags/item",
            "tags/entity_types", "tags/entity_type",
            "tags/fluids", "tags/fluid",
            "tags/game_events", "tags/game_event");
    private LegacyGunPackPaths() {}

    public static @Nullable String legacy(String current) {
        for (var entry : OLD_TO_CURRENT.entrySet()) {
            if (matches(current, entry.getValue())) return entry.getKey() + current.substring(entry.getValue().length());
        }
        return null;
    }

    /** Old directories that can contribute to a listing of this modern directory or an ancestor. */
    public static List<String> legacyDirectories(String directory) {
        List<String> result = new ArrayList<>();
        for (var entry : OLD_TO_CURRENT.entrySet()) {
            String modern = entry.getValue();
            if (matches(directory, modern)) {
                result.add(entry.getKey() + directory.substring(modern.length()));
            } else if (directory.isEmpty() || modern.startsWith(directory + "/")) {
                result.add(entry.getKey());
            }
        }
        return List.copyOf(result);
    }

    public static @Nullable String modern(String legacy) {
        for (var entry : OLD_TO_CURRENT.entrySet()) {
            if (matches(legacy, entry.getKey())) return entry.getValue() + legacy.substring(entry.getKey().length());
        }
        return null;
    }

    private static boolean matches(String path, String root) { return path.equals(root) || path.startsWith(root + "/"); }
}
