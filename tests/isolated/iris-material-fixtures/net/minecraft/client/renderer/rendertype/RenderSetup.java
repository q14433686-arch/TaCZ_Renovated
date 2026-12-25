package net.minecraft.client.renderer.rendertype;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.tacz.guns.mixin.client.ThermalRenderSetupAccessor;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.resources.Identifier;
import java.util.Map;
import java.util.HashMap;

public class RenderSetup implements ThermalRenderSetupAccessor {
    public enum OutlineProperty { AFFECTS_OUTLINE }
    public final RenderPipeline pipeline;
    private final Map<String,Object> textures = new HashMap<>();
    private RenderSetup(RenderPipeline pipeline) { this.pipeline = pipeline; }
    public Map<String,Object> tacz$thermalTextures() { return textures; }
    public static Builder builder(RenderPipeline pipeline) { return new Builder(pipeline); }
    public static Builder nonOitBuilder(RenderPipeline pipeline) { return new Builder(pipeline); }
    public static class Builder {
        private final RenderSetup result;
        Builder(RenderPipeline pipeline) { result = new RenderSetup(pipeline); }
        public Builder withTexture(String name, Identifier texture) { result.textures.put(name, new Texture(texture)); return this; }
        public Builder useLightmap() { return this; }
        public Builder useOverlay() { return this; }
        public Builder sortOnUpload() { return this; }
        public Builder affectsCrumbling() { return this; }
        public Builder setOitPipelines(OitPipelineSet value) { return this; }
        public Builder setOutline(OutlineProperty value) { return this; }
        public Builder setTextureTransform(TextureTransform value) { return this; }
        public RenderSetup createRenderSetup() { return result; }
    }
    public record Texture(Identifier value) implements com.tacz.guns.mixin.client.ThermalTextureBindingAccessor {
        public Identifier tacz$thermalTexture() { return value; }
    }
}