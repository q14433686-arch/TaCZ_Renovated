package net.minecraft.client.renderer.rendertype;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.tacz.guns.mixin.client.ThermalRenderTypeAccessor;
import java.util.Optional;
public class RenderType implements ThermalRenderTypeAccessor {
    private final RenderSetup setup;
    private RenderType(RenderSetup setup) { this.setup = setup; }
    public static RenderType create(String name, RenderSetup setup) { return new RenderType(setup); }
    public RenderPipeline pipeline() { return setup.pipeline; }
    public Optional<Object> outline() { return Optional.empty(); }
    public RenderSetup tacz$thermalSetup() { return setup; }
}
