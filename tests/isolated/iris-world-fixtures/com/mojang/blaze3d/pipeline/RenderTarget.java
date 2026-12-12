package com.mojang.blaze3d.pipeline;
import com.mojang.renderpearl.api.textures.GpuTextureView;
public class RenderTarget {
    public GpuTextureView view;
    public RenderTarget(GpuTextureView view) { this.view = view; }
    public GpuTextureView getColorTextureView() { return view; }
}
