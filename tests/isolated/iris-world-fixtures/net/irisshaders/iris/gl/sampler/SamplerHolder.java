package net.irisshaders.iris.gl.sampler;
import com.mojang.blaze3d.textures.GpuTextureView;
import java.util.function.Supplier;
public interface SamplerHolder {
    record TextureBinding(Object key, Supplier<GpuTextureView> texture, Supplier<GlSampler> sampler) {}
}
