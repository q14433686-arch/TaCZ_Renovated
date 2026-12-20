package com.tacz.guns.client.resource.index;

/** Fake client index, not an actual resource-pack index. */
public record ClientGunIndex(String type, String name) {
    public String getType() { return type; }
    public String getName() { return name; }
}
