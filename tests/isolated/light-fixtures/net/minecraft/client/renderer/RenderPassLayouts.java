package net.minecraft.client.renderer;

import com.mojang.renderpearl.api.pipeline.RenderPassLayout;

public final class RenderPassLayouts {
    public static final RenderPassLayout COLOR_DEPTH = new RenderPassLayout();
    public static final RenderPassLayout COLOR_ONLY = new RenderPassLayout();
    private RenderPassLayouts() {}
}