package com.google.gson;

/** Minimal tree API for TuningProfile contracts. There is no JSON text parser here. */
public class JsonElement {
    public boolean isJsonObject() { return false; }
    public boolean isJsonPrimitive() { return false; }
    public JsonObject getAsJsonObject() { throw new IllegalStateException("not an object"); }
    public JsonPrimitive getAsJsonPrimitive() { throw new IllegalStateException("not a primitive"); }
    public String getAsString() { throw new IllegalStateException("not a primitive"); }
}
