package net.minecraft.client.renderer.rendertype;
import net.minecraft.resources.Identifier;
import net.minecraft.client.renderer.RenderPipelines;
public final class RenderTypes {
    public static RenderType entityCutout(Identifier texture) { return entityCutout(texture, false); }
    public static RenderType entityCutout(Identifier texture, boolean outline) { return RenderType.create("cutout", RenderSetup.builder(RenderPipelines.ENTITY_CUTOUT).withTexture("Sampler0", texture).createRenderSetup()); }
    public static RenderType entityTranslucent(Identifier texture) { return entityTranslucent(texture, false); }
    public static RenderType entityTranslucent(Identifier texture, boolean outline) { return RenderType.create("translucent", RenderSetup.builder(RenderPipelines.ENTITY_TRANSLUCENT).withTexture("Sampler0", texture).createRenderSetup()); }
}
