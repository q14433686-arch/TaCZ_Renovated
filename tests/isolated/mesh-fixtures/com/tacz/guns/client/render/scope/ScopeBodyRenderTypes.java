package com.tacz.guns.client.render.scope;
import net.minecraft.client.renderer.rendertype.RenderType; import net.minecraft.resources.Identifier;
/** Stand-in for the independently tested mask gate. */
public final class ScopeBodyRenderTypes {
    public static boolean ready; public static int calls;
    public static RenderType clipForViewmodel(RenderType original, Identifier texture, boolean applies) {
        calls++; return ready && applies && texture != null ? new RenderType("clipped",texture) : original;
    }
}
