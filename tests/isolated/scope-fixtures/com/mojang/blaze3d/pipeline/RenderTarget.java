package com.mojang.blaze3d.pipeline;

import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;

/** Java lifecycle stand-in; it allocates no device resources. */
public class RenderTarget {
    public int width, height;
    protected GpuTexture colorTexture;
    protected GpuTextureView colorTextureView;
    public GpuTexture getColorTexture() { return colorTexture; }
    public GpuTextureView getColorTextureView() { return colorTextureView; }
    public void destroyBuffers() {
        if (colorTexture != null) colorTexture.close();
        if (colorTextureView != null) colorTextureView.close();
        colorTexture = null;
        colorTextureView = null;
    }
}
