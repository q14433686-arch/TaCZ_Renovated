package net.minecraft.client.renderer.feature;
import net.minecraft.client.renderer.rendertype.RenderType;
public final class ModelFeatureRenderer {
    public record Submit<S>(RenderType renderType, Object pose, Object model, S state, int lightCoords,
                            int overlayCoords, int tintedColor, Object uvMapping, Object sheetedDecalPose) { }
}
