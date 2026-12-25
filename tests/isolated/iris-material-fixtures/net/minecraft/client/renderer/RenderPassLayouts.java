package net.minecraft.client.renderer;

import com.mojang.renderpearl.api.pipeline.RenderPassLayout;

/** 26.4 pass-layout constants used by static pipeline registration and prewarm. */
public final class RenderPassLayouts {
    public static final RenderPassLayout COLOR_ONLY = new RenderPassLayout();
    public static final RenderPassLayout DEPTH_ONLY = new RenderPassLayout();
    public static final RenderPassLayout COLOR_DEPTH = new RenderPassLayout();
    public static final RenderPassLayout WATER_MASK = new RenderPassLayout();
    public static final RenderPassLayout OIT = new RenderPassLayout();
    private RenderPassLayouts() {}
}