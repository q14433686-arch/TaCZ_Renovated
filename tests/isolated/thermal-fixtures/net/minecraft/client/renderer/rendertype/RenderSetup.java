package net.minecraft.client.renderer.rendertype;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.tacz.guns.mixin.client.ThermalRenderSetupAccessor;
import com.tacz.guns.mixin.client.ThermalTextureBindingAccessor;
import net.minecraft.client.renderer.oit.OitStage;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.resources.Identifier;
public final class RenderSetup implements ThermalRenderSetupAccessor {
    public final RenderPipeline pipeline;
    private final Map<String, Object> textures;
    public RenderSetup(RenderPipeline pipeline, Map<String, Object> textures) { this.pipeline = pipeline; this.textures = textures; }
    public Map<String, ?> tacz$thermalTextures() { return textures; }
    public Function<OitStage, RenderPipeline> tacz$pipelineProvider() { return stage -> pipeline; }
    public static Builder builder(RenderPipeline pipeline) { return new Builder(pipeline); }
    public static Builder nonOitBuilder(RenderPipeline pipeline) { return new Builder(pipeline); }
    public record Binding(Identifier location) implements ThermalTextureBindingAccessor {
        public Identifier tacz$thermalTexture() { return location; }
    }
    public static final class Builder {
        private final RenderPipeline pipeline;
        private final Map<String, Object> textures = new LinkedHashMap<>();
        public Builder(RenderPipeline pipeline) { this.pipeline = pipeline; }
        public Builder withTexture(String name, Identifier id) { textures.put(name, new Binding(id)); return this; }
        public RenderSetup createRenderSetup() { return new RenderSetup(pipeline, textures); }
    }
}