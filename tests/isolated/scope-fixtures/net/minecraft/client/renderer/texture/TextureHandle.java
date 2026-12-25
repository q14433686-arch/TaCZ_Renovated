package net.minecraft.client.renderer.texture;

import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;

/** 26.4 sampler view contract; registry ownership moved to TextureResources. */
public interface TextureHandle {
    GpuTextureView textureView();
    GpuSampler sampler();
}