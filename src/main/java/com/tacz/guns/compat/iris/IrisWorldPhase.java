package com.tacz.guns.compat.iris;

import java.util.Map;

/**
 * Select the corresponding Iris 1.12 HAND key for the actual world render pass.
 * This operates only on pipelines successfully assigned to HAND by TaCZ. A single
 * material may be submitted in an opaque hand pass or a blended level pass; its
 * blend state alone cannot identify the pass that is currently drawing it.
 */
public final class IrisWorldPhase {
    private static final Map<String, String> TO_TRANSLUCENT = Map.ofEntries(
            Map.entry("HAND_CUTOUT", "HAND_TRANSLUCENT"),
            Map.entry("HAND_CUTOUT_GLINT", "HAND_TRANSLUCENT_GLINT"),
            Map.entry("HAND_CUTOUT_GLINT_DIFFUSE", "HAND_TRANSLUCENT_GLINT_DIFFUSE"),
            Map.entry("HAND_CUTOUT_GLINT_SPECIAL", "HAND_TRANSLUCENT_GLINT_SPECIAL"),
            Map.entry("HAND_CUTOUT_GLINT_ARMOR", "HAND_TRANSLUCENT_GLINT_ARMOR"),
            Map.entry("HAND_CUTOUT_BRIGHT", "HAND_WATER_BRIGHT"),
            Map.entry("HAND_CUTOUT_DIFFUSE", "HAND_WATER_DIFFUSE"),
            Map.entry("HAND_TEXT", "HAND_TEXT_TRANSLUCENT"));
    private static final Map<String, String> TO_OPAQUE = Map.ofEntries(
            Map.entry("HAND_TRANSLUCENT", "HAND_CUTOUT"),
            Map.entry("HAND_TRANSLUCENT_GLINT", "HAND_CUTOUT_GLINT"),
            Map.entry("HAND_TRANSLUCENT_GLINT_DIFFUSE", "HAND_CUTOUT_GLINT_DIFFUSE"),
            Map.entry("HAND_TRANSLUCENT_GLINT_SPECIAL", "HAND_CUTOUT_GLINT_SPECIAL"),
            Map.entry("HAND_TRANSLUCENT_GLINT_ARMOR", "HAND_CUTOUT_GLINT_ARMOR"),
            Map.entry("HAND_WATER_BRIGHT", "HAND_CUTOUT_BRIGHT"),
            Map.entry("HAND_WATER_DIFFUSE", "HAND_CUTOUT_DIFFUSE"),
            Map.entry("HAND_TEXT_TRANSLUCENT", "HAND_TEXT"));

    private IrisWorldPhase() {}

    public static boolean needsAdaptation(Object phase, Object key) {
        return replacement(phase, key) != null;
    }

    /** Return the original for unknown keys, phases, missing enum constants and non-TaCZ assignments. */
    public static Object select(boolean ownedHandAssignment, Object phase, Object key) {
        if (!ownedHandAssignment || !(key instanceof Enum<?> original)) return key;
        String target = replacement(phase, key);
        if (target == null) return key;
        try {
            @SuppressWarnings({"rawtypes", "unchecked"})
            Object selected = Enum.valueOf((Class) original.getDeclaringClass(), target);
            return selected;
        } catch (IllegalArgumentException | SecurityException unavailable) {
            return key;
        }
    }

    private static String replacement(Object phase, Object key) {
        if (!(phase instanceof Enum<?> p) || !(key instanceof Enum<?> k)) return null;
        return switch (p.name()) {
            case "TRANSLUCENT" -> TO_TRANSLUCENT.get(k.name());
            case "OPAQUE" -> TO_OPAQUE.get(k.name());
            default -> null;
        };
    }
}
