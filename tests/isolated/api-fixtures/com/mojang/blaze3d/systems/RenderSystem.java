package com.mojang.blaze3d.systems;

import com.mojang.renderpearl.api.device.DeviceInfo;
import com.mojang.renderpearl.api.device.GpuDevice;

/** Minimal backend fixture; no GPU or native context exists. */
public final class RenderSystem {
    public static String backend = "OpenGL";
    public static boolean deviceUnavailable;
    public static int deviceQueries;
    private static final GpuDevice DEVICE = () -> new DeviceInfo(backend);

    public static GpuDevice getDevice() {
        deviceQueries++;
        if (deviceUnavailable) throw new IllegalStateException("not initialized");
        return DEVICE;
    }
}
