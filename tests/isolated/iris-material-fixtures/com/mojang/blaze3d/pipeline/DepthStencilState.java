package com.mojang.blaze3d.pipeline;
import com.mojang.blaze3d.platform.CompareOp;
public record DepthStencilState(CompareOp depthTest, boolean depthWrite) {
    public static final DepthStencilState DEFAULT = new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true);
}
