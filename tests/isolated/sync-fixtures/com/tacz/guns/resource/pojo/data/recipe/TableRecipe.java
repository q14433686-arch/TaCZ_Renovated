package com.tacz.guns.resource.pojo.data.recipe;
import com.google.gson.JsonElement;
/** Minimal recipe substitute; it does not perform real Gson deserialization. */
public final class TableRecipe {
    private final JsonElement source;
    public TableRecipe(JsonElement source) { this.source = source; }
    public static String validationError(TableRecipe recipe) {
        return recipe == null || recipe.source.getAsJsonObject().has("invalid") ? "invalid recipe" : null;
    }
}
