package com.google.gson;
public final class JsonPrimitive extends JsonElement {
    private final Object value;
    public JsonPrimitive(Object value) { this.value = value; }
    @Override public boolean isJsonPrimitive() { return true; }
    @Override public JsonPrimitive getAsJsonPrimitive() { return this; }
    @Override public String getAsString() { return value.toString(); }
    public boolean isString() { return value instanceof String; }
    @Override public String toString() { return isString() ? "\"" + value + "\"" : value.toString(); }
}
