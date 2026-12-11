package net.minecraft.client.renderer.texture;

import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;

public abstract class AbstractTexture implements AutoCloseable {
    protected GpuTexture texture;
    protected GpuTextureView textureView;
    protected GpuSampler sampler;
    public GpuTexture getTexture() { return texture; }
    public GpuTextureView getTextureView() { return textureView; }
    public GpuSampler getSampler() { return sampler; }
    @Override public void close() {}
}
