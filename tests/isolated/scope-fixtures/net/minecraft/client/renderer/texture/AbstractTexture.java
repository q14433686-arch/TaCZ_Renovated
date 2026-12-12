package net.minecraft.client.renderer.texture;

import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;

/** Minimal MC-like ownership/getter contract; no real GPU or sampler cache. */
public abstract class AbstractTexture implements AutoCloseable {
    protected GpuTexture texture;
    protected GpuTextureView textureView;
    protected GpuSampler sampler = new GpuSampler();
    public GpuTexture getTexture() {
        if (texture == null) throw new IllegalStateException("Texture does not exist");
        return texture;
    }
    public GpuTextureView getTextureView() {
        if (textureView == null) throw new IllegalStateException("Texture view does not exist");
        return textureView;
    }
    public GpuSampler getSampler() { return sampler; }
    @Override public void close() {
        if (texture != null) { texture.close(); texture = null; }
        if (textureView != null) { textureView.close(); textureView = null; }
    }
}
