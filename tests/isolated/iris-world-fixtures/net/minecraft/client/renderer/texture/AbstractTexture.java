package net.minecraft.client.renderer.texture;
import com.mojang.blaze3d.textures.GpuTextureView;
public class AbstractTexture {
    public GpuTextureView view;
    public AbstractTexture(GpuTextureView view) { this.view = view; }
    public GpuTextureView getTextureView() { return view; }
}
