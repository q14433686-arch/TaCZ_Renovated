package com.tacz.guns.crafting;
import com.google.gson.JsonElement;
public final class RecipeCompat {
    public static boolean isVanillaCraftingRecipe(JsonElement element) {
        return element != null && element.isJsonObject() && element.getAsJsonObject().has("vanilla");
    }
}
