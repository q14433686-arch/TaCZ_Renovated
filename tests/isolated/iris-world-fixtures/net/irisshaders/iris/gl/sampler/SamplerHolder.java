package net.irisshaders.iris.gl.sampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.function.Supplier;
public interface SamplerHolder {
    record TextureBinding(Object key, Supplier<GpuTextureView> texture, Supplier<GlSampler> sampler) {}
}
