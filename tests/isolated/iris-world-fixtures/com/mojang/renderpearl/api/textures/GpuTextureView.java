package com.mojang.renderpearl.api.textures;
public class GpuTextureView {
    public final GpuTexture texture = new GpuTexture();
    public final int width, height;
    public boolean closed;
    public GpuTextureView(int width, int height) { this.width = width; this.height = height; }
    public boolean isClosed() { return closed; }
    public GpuTexture texture() { return texture; }
    public int getWidth(int mip) { return width; }
    public int getHeight(int mip) { return height; }
}
