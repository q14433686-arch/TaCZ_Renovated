package com.tacz.guns.entity.sync.core;

/** Minimal packet entry; neither the wire codec nor a serializer is modeled. */
public record DataEntry(Object key, Object value) {
    public Object getKey() { return key; }
    public Object getValue() { return value; }
}
