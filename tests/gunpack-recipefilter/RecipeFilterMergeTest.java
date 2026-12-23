package com.tacz.guns.resource.filter;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.resources.Identifier;

/**
 * Standalone regression for the RecipeFilter wire guards ported from the sister line:
 * an empty whitelist stays unrestricted (not reject-everything), a nonempty wholly-malformed
 * whitelist serializes to {@code ^(?!)$} (stays rejecting), merge is additive, blacklist wins.
 *
 * <p>Uses entries that avoid {@code GunMod.LOGGER} (unparseable ids, not bad regex) so no FML
 * loader is required. {@code Identifier} is a pure string type here.</p>
 */
public final class RecipeFilterMergeTest {
    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(RecipeFilter.class, new RecipeFilter.Deserializer())
            .create();

    public static void main(String[] args) {
        // 1. Empty whitelist → unrestricted (the wire writes [] for an omitted key).
        RecipeFilter empty = GSON.fromJson("{\"whitelist\":[]}", RecipeFilter.class);
        check(empty.contains(id("tacz", "any")), "empty whitelist must be unrestricted");

        // 2. Round-trip: empty whitelist serializes back to [].
        String emptyJson = GSON.toJson(empty);
        check(emptyJson.contains("\"whitelist\":[]"), "empty whitelist serializes to []: " + emptyJson);

        // 3. Nonempty wholly-malformed whitelist stays rejecting (not unrestricted).
        //    "inv@lid" contains a character outside the Identifier charset, so tryParse yields
        //    null and the entry is skipped — leaving a nonempty filter list of empty literals.
        RecipeFilter malformed = GSON.fromJson("{\"whitelist\":[\"inv@lid\"]}", RecipeFilter.class);
        String malformedJson = GSON.toJson(malformed);
        check(malformedJson.contains("^(?!)$"), "malformed nonempty whitelist serializes to ^(?!)$: " + malformedJson);
        check(!malformed.contains(id("tacz", "anything")), "malformed whitelist must reject");

        // 4. Merge is additive across packs.
        RecipeFilter a = GSON.fromJson("{\"whitelist\":[\"tacz:a\"]}", RecipeFilter.class);
        RecipeFilter b = GSON.fromJson("{\"whitelist\":[\"tacz:b\"]}", RecipeFilter.class);
        a.merge(b);
        check(a.contains(id("tacz", "a")) && a.contains(id("tacz", "b")), "merged whitelist allows both");
        check(!a.contains(id("tacz", "c")), "merged whitelist still rejects c");

        // 5. Blacklist wins over whitelist.
        RecipeFilter wlBl = GSON.fromJson("{\"whitelist\":[\"tacz:x\"],\"blacklist\":[\"tacz:x\"]}", RecipeFilter.class);
        check(!wlBl.contains(id("tacz", "x")), "blacklist wins");

        System.out.println("PASS: recipe filter empty-whitelist/malformed-list guards + additive merge + blacklist precedence");
    }

    private static Identifier id(String ns, String path) {
        return Identifier.fromNamespaceAndPath(ns, path);
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            System.err.println("FAIL: " + message);
            System.exit(1);
        }
    }
}