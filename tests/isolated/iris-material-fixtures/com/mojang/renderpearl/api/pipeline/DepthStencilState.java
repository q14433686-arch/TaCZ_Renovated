package com.mojang.renderpearl.api.pipeline;
public record DepthStencilState(CompareOp depthTest, boolean depthWrite) {
    public static final DepthStencilState DEFAULT = new DepthStencilState(CompareOp.LEQUAL, true);
}
