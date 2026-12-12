package net.minecraft.client.renderer.rendertype;
import com.tacz.guns.mixin.client.ThermalRenderTypeAccessor;
public final class RenderType implements ThermalRenderTypeAccessor {
    public final String name;
    public final RenderSetup setup;
    private RenderType(String name, RenderSetup setup) { this.name = name; this.setup = setup; }
    public static RenderType create(String name, RenderSetup setup) { return new RenderType(name, setup); }
    public RenderSetup tacz$thermalSetup() { return setup; }
}
