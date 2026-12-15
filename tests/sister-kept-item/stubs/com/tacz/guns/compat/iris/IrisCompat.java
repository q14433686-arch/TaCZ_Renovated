package com.tacz.guns.compat.iris;

/** Test-only Iris phase double. */
public final class IrisCompat {
    private IrisCompat() {}
    public static boolean isHandRendererActive() { return false; }
    public static boolean isHandRenderingSolid() { return true; }
}
