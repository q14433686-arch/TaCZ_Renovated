package com.google.gson;
import java.util.*;
public class JsonObject extends JsonElement {
    private final Map<String, JsonElement> values = new HashMap<>();
    public void add(String name, JsonElement value) { values.put(name, value); }
    public void addProperty(String name, boolean value) { add(name, JsonElement.scalar(value)); }
    public void addProperty(String name, Number value) { add(name, JsonElement.scalar(value)); }
    public void addProperty(String name, String value) { add(name, JsonElement.scalar(value)); }
    public boolean has(String name) { return values.containsKey(name); }
    public JsonElement get(String name) { return values.get(name); }
    public JsonArray getAsJsonArray(String name) { return (JsonArray) get(name); }
    public JsonObject getAsJsonObject(String name) { return (JsonObject) get(name); }
}
