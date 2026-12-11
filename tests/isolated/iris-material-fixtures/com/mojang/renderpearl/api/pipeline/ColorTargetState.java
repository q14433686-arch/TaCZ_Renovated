package com.mojang.renderpearl.api.pipeline;
public final class ColorTargetState {
    public static final ColorTargetState DEFAULT = new ColorTargetState(BlendFunction.TRANSLUCENT);
    public ColorTargetState(BlendFunction blend) {}
}
