package com.tacz.guns.resource;
import com.google.gson.*;
import com.tacz.guns.resource.filter.RecipeFilter;
public final class CommonAssetsManager {
    public static final Gson GSON = new GsonBuilder().setStrictness(Strictness.LENIENT)
            .registerTypeAdapter(RecipeFilter.class, new RecipeFilter.Deserializer()).create();
}
