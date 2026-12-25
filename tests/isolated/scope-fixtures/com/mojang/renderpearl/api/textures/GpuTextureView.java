package com.mojang.renderpearl.api.textures;
public final class GpuTextureView {
    public final GpuTexture texture;
    public boolean closed;
    public GpuTextureView(GpuTexture texture) { this.texture = texture; }
    public boolean isClosed() { return closed; }
    public void close() { closed = true; }
}