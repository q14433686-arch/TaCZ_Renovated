package net.minecraft.client.renderer;

import com.mojang.renderpearl.api.pipeline.BindGroupLayout;

public final class BindGroupLayouts {
    public static final BindGroupLayout LIGHTING = new BindGroupLayout();
    public static final BindGroupLayout SAMPLER0 = new BindGroupLayout();
    public static final BindGroupLayout SAMPLER1 = new BindGroupLayout();
    public static final BindGroupLayout SAMPLER2 = new BindGroupLayout();
    public static final BindGroupLayout SAMPLER0_SAMPLER2 = new BindGroupLayout();
    private BindGroupLayouts() {}
}