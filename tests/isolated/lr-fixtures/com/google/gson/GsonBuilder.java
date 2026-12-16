package com.google.gson; public class GsonBuilder {
 public GsonBuilder setStrictness(Strictness value) { return this; }
 public GsonBuilder registerTypeAdapter(Class<?> type, Object adapter) { return this; }
 public Gson create() { return new Gson(); }
}
