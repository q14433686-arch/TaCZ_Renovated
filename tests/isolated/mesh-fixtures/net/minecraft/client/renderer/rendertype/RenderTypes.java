package net.minecraft.client.renderer.rendertype;
import net.minecraft.resources.Identifier;
public final class RenderTypes {
    public static RenderType entityCutout(Identifier texture){return new RenderType("cutout",texture);}
    public static RenderType entityTranslucent(Identifier texture){return new RenderType("translucent",texture);}
}
