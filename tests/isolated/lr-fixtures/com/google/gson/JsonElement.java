package com.google.gson;
public class JsonElement {
    public String getAsString() { return ""; }
    public boolean isJsonObject() { return false; }
    public boolean isJsonArray() { return false; }
    public JsonObject getAsJsonObject() { throw new UnsupportedOperationException(); }
    public JsonArray getAsJsonArray() { throw new UnsupportedOperationException(); }
}
