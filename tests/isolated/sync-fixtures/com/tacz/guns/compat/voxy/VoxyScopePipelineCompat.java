package com.tacz.guns.compat.voxy;
public final class VoxyScopePipelineCompat {
    public static boolean available, built, failEnsure;
    public static boolean isAvailable() { return available; }
    public static boolean isBuiltFor(Object voxy) { return built; }
    public static void ensureBuilt(Object voxy) { if (failEnsure) throw new IllegalStateException("fixture Voxy failure"); built = true; }
    public static void onRendererRebuilt() { built = false; }
}
