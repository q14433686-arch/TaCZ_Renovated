package com.tacz.guns.resource.convert;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

/** Deliberately does not execute the real NeoForge/Minecraft codecs or validate ingredients. */
public class ConversionValidation {
    public static void validate(Object codec, Object ops, JsonElement json, PackConversionPlan plan, String path) {}
    public static void validateIngredient(Object ops, JsonElement json, PackConversionPlan plan, String path) {}
    static JsonObject recipeCopy(JsonObject json, PackConversionPlan plan) { return json; }
}
