package com.google.gson;
public class JsonElement {
    protected Object value;
    public JsonArray getAsJsonArray() { return (JsonArray) this; }
    public JsonObject getAsJsonObject() { return (JsonObject) this; }
    public boolean isJsonObject() { return this instanceof JsonObject; }
    public boolean isJsonPrimitive() { return !(this instanceof JsonObject) && !(this instanceof JsonArray); }
    public JsonElement getAsJsonPrimitive() { return this; }
    public boolean isString() { return value instanceof String; }
    public float getAsFloat() { return ((Number) value).floatValue(); }
    public int getAsInt() { return ((Number) value).intValue(); }
    public boolean getAsBoolean() { return (Boolean) value; }
    public String getAsString() { return (String) value; }
    static JsonElement scalar(Object value) { JsonElement e = new JsonElement(); e.value = value; return e; }
}
