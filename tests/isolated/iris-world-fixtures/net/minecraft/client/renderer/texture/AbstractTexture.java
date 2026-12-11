package net.minecraft.client.renderer.texture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
public class AbstractTexture {
    public GpuTextureView view;
    public AbstractTexture(GpuTextureView view) { this.view = view; }
    public GpuTextureView getTextureView() { return view; }
}
