package com.mojang.blaze3d.pipeline;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;

public final class TextureTarget extends RenderTarget {
    public static int allocations;
    public static boolean failNext;
    public static TextureTarget lastCreated;
    public boolean failDestroy;
    public TextureTarget(String label, int width, int height, GpuFormat color, GpuFormat depth) {
        if (failNext) { failNext = false; throw new IllegalStateException("fixture allocation failure"); }
        allocations++;
        this.width = width;
        this.height = height;
        colorTexture = new GpuTexture();
        colorTextureView = new GpuTextureView(colorTexture);
        lastCreated = this;
    }
    @Override public void destroyBuffers() {
        if (failDestroy) throw new IllegalStateException("fixture destruction failure");
        super.destroyBuffers();
    }
}
