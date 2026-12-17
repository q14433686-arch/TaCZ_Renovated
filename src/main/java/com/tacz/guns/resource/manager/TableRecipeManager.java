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
import net.neoforged.neoforge.common.conditions.ConditionalOps;
import org.jetbrains.annotations.NotNull;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

public class TableRecipeManager extends CommonDataManager<TableRecipe> {
    private static final String RECIPE_TYPE_ID = resolveRecipeTypeId();
    private static final String LEGACY_RECIPE_DIRECTORY = "recipes";
    private static final FileToIdConverter LEGACY_CONVERTER = FileToIdConverter.json(LEGACY_RECIPE_DIRECTORY);

    private final Predicate<Identifier> registryAllows;
    private final Predicate<JsonElement> legacyConditionsMatch;
    /** Condition evaluator for this reload's recipe/ entries; null keeps the registry-only contract. */
    private final Predicate<JsonElement> currentConditionsMatched;

    /** Without a reload context, conditional legacy recipes must not be enabled by accident. */
    public TableRecipeManager(Predicate<Identifier> registryAllows) {
        this(registryAllows, ignored -> { throw new IllegalStateException("No NeoForge reload condition context"); }, null);
    }

    public TableRecipeManager(Predicate<Identifier> registryAllows, Predicate<JsonElement> legacyConditionsMatch) {
        this(registryAllows, legacyConditionsMatch, null);
    }

    public TableRecipeManager(Predicate<Identifier> registryAllows, Predicate<JsonElement> legacyConditionsMatch,
                              Predicate<JsonElement> currentConditionsMatched) {
        // 目录与原版数据包配方一致（data/<ns>/recipe），这是上游的既定布局，不能改。
        // 旧枪包的 data/<ns>/recipes（复数）由下面的 prepare() 覆写额外扫描。
        super(DataType.RECIPES, TableRecipe.class, CommonAssetsManager.GSON, "recipe", "TableRecipeLoader");
        this.registryAllows = Objects.requireNonNull(registryAllows);
        this.legacyConditionsMatch = Objects.requireNonNull(legacyConditionsMatch);
        this.currentConditionsMatched = currentConditionsMatched;
    }

    @NotNull
    @Override
    protected Map<Identifier, JsonElement> prepare(ResourceManager pResourceManager, ProfilerFiller pProfiler) {
        Map<Identifier, JsonElement> legacy =
                ResourceScanner.scanDirectory(pResourceManager, LEGACY_CONVERTER, CommonAssetsManager.GSON);
        Map<Identifier, JsonElement> current = super.prepare(pResourceManager, pProfiler);
        if (!legacy.isEmpty()) {
            GunMod.LOGGER.info(getMarker(),
                    "Found {} recipe file(s) in legacy 'recipes/' directory (old gun pack layout), {} in 'recipe/'.",
                    legacy.size(), current.size());
        }
        return selectRecipes(legacy, current);
    }

    /** Merge first, so a disabled current recipe still shadows a same-ID legacy recipe. */
    Map<Identifier, JsonElement> selectRecipes(Map<Identifier, JsonElement> legacy, Map<Identifier, JsonElement> current) {
        Map<Identifier, JsonElement> merged = new LinkedHashMap<>(legacy);
        merged.putAll(current);
        var iterator = merged.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            JsonElement source = entry.getValue();
            JsonElement body = recipeBody(source);
            if (isGunSmithTableRecipe(body)) {
                if (!conditionsAllow(entry.getKey(), source, current.containsKey(entry.getKey()))) {
                    iterator.remove();
                } else {
                    // ConditionalOps can store a map under neoforge:value. The
                    // server already checked its wrapper; clients need the body.
                    entry.setValue(body);
                }
            }
        }
        return merged;
    }

    private static JsonElement recipeBody(JsonElement source) {
        if (source != null && source.isJsonObject()) {
            JsonObject object = source.getAsJsonObject();
            if (object.has(ConditionalOps.DEFAULT_CONDITIONS_KEY) && object.has(ConditionalOps.CONDITIONAL_VALUE_KEY)) {
                return object.get(ConditionalOps.CONDITIONAL_VALUE_KEY);
            }
        }
        return source;
    }

    private boolean conditionsAllow(Identifier id, JsonElement element, boolean fromCurrentDirectory) {
        JsonObject object = element.getAsJsonObject();
        boolean hasNeoConditions = object.has(ConditionalOps.DEFAULT_CONDITIONS_KEY);
        // Preserve the existing Fabric-key registry check; NeoForge does not itself
        // interpret Fabric-only conditions, so this does not promise Fabric support.
        if (object.has("fabric:load_conditions")) {
            try {
                if (!registryAllows.test(id)) {
                    return false;
                }
            } catch (RuntimeException exception) {
                GunMod.LOGGER.error(getMarker(), "Skipping workbench recipe {}: cannot check the recipe registry", id, exception);
                return false;
            }
        }
        if (hasNeoConditions) {
            if (fromCurrentDirectory) {
                // The dynamic registry stays the authority whenever this reload's lookup
                // can see the entry: an already-evaluated registry wins and its conditions
                // must not be re-run against a different context.
                try {
                    if (registryAllows.test(id)) {
                        return true;
                    }
                } catch (RuntimeException exception) {
                    GunMod.LOGGER.error(getMarker(), "Skipping workbench recipe {}: cannot check the recipe registry", id, exception);
                    return false;
                }
                // 26.2: ReloadableServerRegistries only reloads loot data during the
                // stage-1 registry reload, so recipe/ entries loaded by this very reload
                // are absent from the lookup. Evaluate this recipe's own conditions with
                // the reload context instead. The legacy predicate stays legacy-only so a
                // disabled current recipe can never be rescued by an enabled legacy one;
                // without a wired evaluator the registry decision is final.
                if (currentConditionsMatched == null) {
                    return false;
                }
                try {
                    return currentConditionsMatched.test(element);
                } catch (RuntimeException exception) {
                    GunMod.LOGGER.error(getMarker(), "Skipping workbench recipe {}: cannot evaluate its conditions", id, exception);
                    return false;
                }
            }
            // Legacy recipes/ entries are never registered by the vanilla datapack loader;
            // evaluate them using the current NeoForge reload context instead.
            try {
                return legacyConditionsMatch.test(element);
            } catch (RuntimeException exception) {
                GunMod.LOGGER.error(getMarker(), "Skipping legacy workbench recipe {}: cannot evaluate its conditions", id, exception);
                return false;
            }
        }
        return true;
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
            // Conditions for the selected recipe were checked in prepare(), before
            // the same inputs build both the authoritative data and network caches.
            if (isGunSmithTableRecipe(entry.getValue())) {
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
