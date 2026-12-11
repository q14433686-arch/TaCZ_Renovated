package net.irisshaders.iris.pathways;

import net.minecraft.world.item.ItemStack;

/** Separate-process Iris 1.12-shaped fixture, not an Iris implementation. */
public final class HandRenderer {
    private static HandRenderer instance;
    public static int constructions;
    public boolean active, solid, translucent, failTranslucency, closed;

    private HandRenderer() { constructions++; }
    public static HandRenderer getInstance() {
        if (instance == null) instance = new HandRenderer();
        return instance;
    }
    public static void closeInstance() {
        if (instance != null) instance.closed = true;
        instance = null;
    }
    public static HandRenderer peekInstance() { return instance; }
    public boolean isActive() {
        if (closed) throw new IllegalStateException("closed fixture");
        return active;
    }
    public boolean isRenderingSolid() {
        if (closed) throw new IllegalStateException("closed fixture");
        return solid;
    }
    public boolean isHandTranslucent(ItemStack stack) {
        if (closed || failTranslucency) throw new IllegalStateException("fixture");
        return translucent;
    }
}
