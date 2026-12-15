package com.tacz.guns.config.client;

/** Test-only configuration double. */
public final class RenderConfig {
    private RenderConfig() {}
    public static final Value IRIS_HAND_PHASE_SPLIT_FIX = new Value();
    public static final class Value { public Boolean get() { return false; } }
}
