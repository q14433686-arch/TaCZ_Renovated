package com.google.gson;
import java.util.Collections;
import java.util.Iterator;
public class JsonArray extends JsonElement implements Iterable<JsonElement> {
    public Iterator<JsonElement> iterator() { return Collections.emptyIterator(); }
}
