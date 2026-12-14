package com.tacz.guns.compat.shim.api;

public enum LogicalSide {
    CLIENT,
    SERVER;

    public boolean isServer() {
        return !this.isClient();
    }

    public boolean isClient() {
        return this == CLIENT;
    }
}
