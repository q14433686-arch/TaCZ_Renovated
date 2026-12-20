package com.google.gson;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
public final class JsonObject extends JsonElement {
    private final Map<String, JsonElement> entries = new LinkedHashMap<>();
    @Override public boolean isJsonObject() { return true; }
    @Override public JsonObject getAsJsonObject() { return this; }
    public void add(String key, JsonElement value) { entries.put(key, value); }
    public void addProperty(String key, String value) { add(key, new JsonPrimitive(value)); }
    public void addProperty(String key, Number value) { add(key, new JsonPrimitive(value)); }
    public boolean has(String key) { return entries.containsKey(key); }
    public JsonElement get(String key) { return entries.get(key); }
    public Set<Map.Entry<String, JsonElement>> entrySet() { return entries.entrySet(); }
}
