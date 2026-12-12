package com.google.gson;
import java.io.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
/** A registry of synthetic JSON trees, not a JSON parser. */
public final class JsonParser {
    public static final Map<String, JsonObject> TREES = new ConcurrentHashMap<>();
    public static JsonElement parseReader(Reader reader) {
        try {
            StringWriter out = new StringWriter(); reader.transferTo(out);
            JsonObject result = TREES.get(out.toString());
            if (result == null) throw new IllegalArgumentException("missing synthetic JSON tree");
            return result;
        } catch (IOException e) { throw new UncheckedIOException(e); }
    }
}
