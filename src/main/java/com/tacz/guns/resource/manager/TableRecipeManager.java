package com.tacz.guns.resource.manager;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.tacz.guns.GunMod;
import com.tacz.guns.crafting.RecipeCompat;
import com.tacz.guns.init.ModRecipe;
import com.tacz.guns.resource.CommonAssetsManager;
import com.tacz.guns.resource.network.DataType;
import com.tacz.guns.resource.pojo.data.recipe.TableRecipe;
import com.tacz.guns.util.ResourceScanner;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.Map;

public class TableRecipeManager extends CommonDataManager<TableRecipe> {
    private static final String RECIPE_TYPE_ID = resolveRecipeTypeId();
    private static final String LEGACY_RECIPE_DIRECTORY = "recipes";
    private static final FileToIdConverter LEGACY_CONVERTER = FileToIdConverter.json(LEGACY_RECIPE_DIRECTORY);

    private final java.util.function.Predicate<Identifier> registryAllows;

    public TableRecipeManager(java.util.function.Predicate<Identifier> registryAllows) {
        // 目录与原版数据包配方一致（data/<ns>/recipe），这是上游的既定布局，不能改。
        // 旧枪包的 data/<ns>/recipes（复数）由下面的 prepare() 覆写额外扫描。
        super(DataType.RECIPES, TableRecipe.class, CommonAssetsManager.GSON, "recipe", "TableRecipeLoader");
        this.registryAllows = registryAllows;
    }

    @NotNull
    @Override
    protected Map<Identifier, JsonElement> prepare(ResourceManager pResourceManager, ProfilerFiller pProfiler) {
        Map<Identifier, JsonElement> legacy =
                ResourceScanner.scanDirectory(pResourceManager, LEGACY_CONVERTER, CommonAssetsManager.GSON);
        Map<Identifier, JsonElement> current = super.prepare(pResourceManager, pProfiler);
        if (legacy.isEmpty()) {
            return current;
        }
        Map<Identifier, JsonElement> merged = new LinkedHashMap<>(legacy);
        merged.putAll(current);
        GunMod.LOGGER.info(getMarker(),
                "Found {} recipe file(s) in legacy 'recipes/' directory (old gun pack layout), {} in 'recipe/'.",
                legacy.size(), current.size());
        return merged;
    }

    private static String resolveRecipeTypeId() {
        Identifier id = BuiltInRegistries.RECIPE_TYPE.getKey(ModRecipe.GUN_SMITH_TABLE_CRAFTING.get());
        return id != null ? id.toString() : GunMod.MOD_ID + ":gun_smith_table_crafting";
    }

    @Override
    protected TableRecipe parseJson(JsonElement element) {
        TableRecipe recipe = super.parseJson(element);
        String error = TableRecipe.validationError(recipe);
        if (error != null) {
            // JsonDataManager logs the resource ID and rejects the complete recipe.
            throw new JsonParseException(error);
        }
        return recipe;
    }

    @Override
    protected void apply(Map<Identifier, JsonElement> pObject, ResourceManager pResourceManager, ProfilerFiller pProfiler) {
        Map<Identifier, JsonElement> ours = new LinkedHashMap<>();
        int vanillaLegacy = 0;
        for (Map.Entry<Identifier, JsonElement> entry : pObject.entrySet()) {
            // The 26.3 dynamic recipe registry already evaluated Fabric's conditions against this
            // reload's registries/tags. Never resurrect a disabled recipe in our menu/network cache.
            if (isGunSmithTableRecipe(entry.getValue()) && (!entry.getValue().getAsJsonObject().has("fabric:load_conditions")
                    || registryAllows.test(entry.getKey()))) {
                ours.put(entry.getKey(), entry.getValue());
            } else if (RecipeCompat.isVanillaCraftingRecipe(entry.getValue())) {
                vanillaLegacy++;
            }
        }
        if (vanillaLegacy > 0) {
            GunMod.LOGGER.info(getMarker(),
                    "Left {} vanilla recipe(s) from 'recipes/' to PackResources remapping (RecipeManager registry).",
                    vanillaLegacy);
        }
        GunMod.LOGGER.debug(getMarker(), "Gun smith table recipes: {} candidate(s), {} vanilla crafting skipped",
                ours.size(), vanillaLegacy);
        super.apply(ours, pResourceManager, pProfiler);

        // CommonDataManager caches source JSON even when parsing failed. Sync only recipes
        // present in the validated server data map, including to older clients.
        Map<Identifier, String> validNetworkCache = new LinkedHashMap<>();
        networkCache.forEach((id, json) -> {
            if (dataMap.containsKey(id)) {
                validNetworkCache.put(id, json);
            }
        });
        networkCache = Map.copyOf(validNetworkCache);
    }

    private static boolean isGunSmithTableRecipe(JsonElement element) {
        if (element == null || !element.isJsonObject()) return false;
        JsonObject object = element.getAsJsonObject();
        JsonElement type = object.get("type");
        if (type == null || !type.isJsonPrimitive() || !type.getAsJsonPrimitive().isString()) return false;
        return RECIPE_TYPE_ID.equals(type.getAsString());
    }
}
