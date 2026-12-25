package net.minecraft.client.renderer.texture;

import com.mojang.renderpearl.api.textures.GpuTextureView;

/**
 * 26.4 texture handle (net.minecraft.client.renderer.texture.TextureHandle; replaces 26.3 AbstractTexture).
 * Only textureView() is declared: that is the sole member IrisWorldShaderScopeMask uses for the white-pixel check.
 * Sister 26.4 ScopeMaskTextureHandle overrides textureView() and sampler(); sampler() is not needed here.
 */
public interface TextureHandle {
    GpuTextureView textureView();
}
