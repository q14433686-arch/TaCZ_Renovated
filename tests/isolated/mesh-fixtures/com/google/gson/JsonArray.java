package com.google.gson;
import java.util.*;
public class JsonArray extends JsonElement implements Iterable<JsonElement> {
    private final List<JsonElement> values = new ArrayList<>();
    public void add(JsonElement value) { values.add(value); }
    public void add(Number value) { add(JsonElement.scalar(value)); }
    public void add(Boolean value) { add(JsonElement.scalar(value)); }
    public int size() { return values.size(); }
    public boolean isEmpty() { return values.isEmpty(); }
    public JsonElement get(int index) { return values.get(index); }
    public Iterator<JsonElement> iterator() { return values.iterator(); }
}
