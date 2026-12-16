package com.mojang.blaze3d.systems;
/** Controllable device-information fixture, not a graphics device. */
public final class RenderSystem {
    public static boolean zeroToOne = true, unavailable = false;
    public static int queries;
    public static Device getDevice() {
        queries++;
        if (unavailable) throw new IllegalStateException("device unavailable");
        return new Device();
    }
    public static final class Device { public Info getDeviceInfo() { return new Info(); } }
    public static final class Info { public boolean isZZeroToOne() { return zeroToOne; } }
}
