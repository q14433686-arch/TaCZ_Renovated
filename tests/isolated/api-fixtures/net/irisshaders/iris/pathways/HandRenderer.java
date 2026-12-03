package net.irisshaders.iris.pathways;
import net.minecraft.world.item.ItemStack;
/** Reflection fixture, not an Iris implementation. */
public class HandRenderer {
    public static final HandRenderer INSTANCE = new HandRenderer();
    public boolean active, solid, translucent, failTranslucency;
    public boolean isActive() { return active; }
    public boolean isRenderingSolid() { return solid; }
    public boolean isHandTranslucent(ItemStack stack) {
        if (failTranslucency) throw new IllegalStateException("fixture");
        return translucent;
    }
}
