package com.google.gson;
public class JsonElement {
    protected Object value;
    public JsonArray getAsJsonArray() { return (JsonArray) this; }
    public JsonObject getAsJsonObject() { return (JsonObject) this; }
    public float getAsFloat() { return ((Number) value).floatValue(); }
    public int getAsInt() { return ((Number) value).intValue(); }
    public boolean getAsBoolean() { return (Boolean) value; }
    public String getAsString() { return (String) value; }
    static JsonElement scalar(Object value) { JsonElement e = new JsonElement(); e.value = value; return e; }
}
