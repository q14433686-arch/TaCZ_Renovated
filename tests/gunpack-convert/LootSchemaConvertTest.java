package com.tacz.guns.resource.convert;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Standalone regression for the convert loot-schema walkers (pure Gson, no Minecraft/FML).
 * Same package as the package-private walkers so their statics are reachable.
 */
public final class LootSchemaConvertTest {
    public static void main(String[] args) {
        // alternative condition -> any_of, recursing into term.
        JsonObject condition = JsonParser.parseString(
                "{\"condition\":\"minecraft:alternative\",\"term\":{\"condition\":\"minecraft:inverted\"}}").getAsJsonObject();
        JsonObject rewritten = LootSchema26.condition(condition).getAsJsonObject();
        check("minecraft:any_of".equals(rewritten.get("condition").getAsString()), "alternative -> any_of");
        check("minecraft:inverted".equals(rewritten.getAsJsonObject("term").get("condition").getAsString()), "term recursed");

        // set_count / set_damage / enchant_with_levels ranges gain minecraft:uniform.
        JsonArray functions = new JsonArray();
        for (String name : new String[] {"set_count", "set_damage", "enchant_with_levels"}) {
            JsonObject fn = JsonParser.parseString(
                    "{\"function\":\"minecraft:" + name + "\",\"" + fieldName(name) + "\":{\"min\":1,\"max\":4}}").getAsJsonObject();
            functions.add(fn);
        }
        LootSchema26.modifiers(functions);
        for (String name : new String[] {"set_count", "set_damage", "enchant_with_levels"}) {
            JsonObject fn = functions.get(functions.size() - 1 - indexOf(name)).getAsJsonObject();
            check("minecraft:uniform".equals(fn.getAsJsonObject(fieldName(name)).get("type").getAsString()),
                    name + " range -> uniform");
        }

        // table walk: rolls range gains uniform type, walk does not throw.
        JsonObject table = JsonParser.parseString(
                "{\"pools\":[{\"rolls\":{\"min\":1,\"max\":2},\"entries\":[]}]}").getAsJsonObject();
        LootSchema26.table(table);
        JsonObject pool = table.getAsJsonArray("pools").get(0).getAsJsonObject();
        check("minecraft:uniform".equals(pool.getAsJsonObject("rolls").get("type").getAsString()), "rolls -> uniform");

        // TargetLootSchema is the identical target-side walker.
        JsonObject targetTable = JsonParser.parseString(
                "{\"pools\":[{\"rolls\":{\"min\":3,\"max\":3},\"entries\":[]}]}").getAsJsonObject();
        TargetLootSchema.table(targetTable);
        JsonObject targetPool = targetTable.getAsJsonArray("pools").get(0).getAsJsonObject();
        check("minecraft:uniform".equals(targetPool.getAsJsonObject("rolls").get("type").getAsString()), "target rolls -> uniform");

        System.out.println("PASS: convert loot schema walkers (alternative->any_of, uniform ranges, table walk)");
    }

    private static String fieldName(String function) {
        return switch (function) {
            case "set_count" -> "count";
            case "set_damage" -> "damage";
            default -> "levels";
        };
    }

    private static int indexOf(String name) {
        return switch (name) {
            case "set_count" -> 2;
            case "set_damage" -> 1;
            default -> 0;
        };
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            System.err.println("FAIL: " + message);
            System.exit(1);
        }
    }
}