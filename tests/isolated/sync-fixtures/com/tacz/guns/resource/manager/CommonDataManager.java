package com.tacz.guns.resource.manager;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.tacz.guns.resource.network.DataType;
import com.tacz.guns.resource.pojo.data.recipe.TableRecipe;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.profiling.ProfilerFiller;
import java.util.LinkedHashMap;
import java.util.Map;

/** Minimal parent substitute, not NeoForge reload or Gson parsing. */
public class CommonDataManager<T> {
    protected final Map<Identifier, T> dataMap = new LinkedHashMap<>();
    protected Map<Identifier, String> networkCache;
    public CommonDataManager(DataType type, Class<T> data, Object gson, String directory, String marker) {}
    protected Map<Identifier, JsonElement> prepare(ResourceManager resources, ProfilerFiller profiler) { return resources.current; }
    protected void apply(Map<Identifier, JsonElement> entries, ResourceManager resources, ProfilerFiller profiler) {
        dataMap.clear();
        var cache = new LinkedHashMap<Identifier, String>();
        entries.forEach((id, element) -> {
            cache.put(id, element.toString());
            try { dataMap.put(id, parseJson(element)); } catch (JsonParseException ignored) {}
        });
        networkCache = cache;
    }
    @SuppressWarnings("unchecked") protected T parseJson(JsonElement element) { return (T) new TableRecipe(element); }
    protected String getMarker() { return "fixture"; }
    public Map<Identifier, T> getAllData() { return dataMap; }
    public Map<Identifier, String> getNetworkCache() { return networkCache; }
}
