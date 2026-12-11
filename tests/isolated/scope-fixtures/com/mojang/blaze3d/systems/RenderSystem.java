package com.mojang.blaze3d.systems;

import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import org.joml.Vector4f;

/** Tracks clear requests but does not allocate a device or execute GPU commands. */
public final class RenderSystem {
    public static boolean failNextClear;
    public static boolean activeRenderPass;
    public static int clears;
    private static final SamplerCache CACHE = new SamplerCache();
    private static final Device DEVICE = new Device();
    public static SamplerCache getSamplerCache() { return CACHE; }
    public static Device getDevice() { return DEVICE; }
    public static final class SamplerCache {
        public GpuSampler getClampToEdge(FilterMode filter) { return new GpuSampler(); }
    }
    public static final class Device {
        public Encoder createCommandEncoder() { return new Encoder(); }
    }
    public static final class Encoder {
        public void clearColorTexture(GpuTexture texture, Vector4f color) {
            if (activeRenderPass) throw new IllegalStateException("cannot clear during a render pass");
            if (texture == null || texture.closed) throw new IllegalStateException("invalid texture");
            if (failNextClear) {
                failNextClear = false;
                throw new IllegalStateException("fixture clear failure");
            }
            clears++;
            texture.clearColor = color;
        }
    }
}
