package com.mojang.renderpearl.api.pipeline;
public record DepthStencilState(CompareOp depthTest, boolean writeDepth, float depthBiasScaleFactor, float depthBiasConstant) {
    public static final DepthStencilState DEFAULT = new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, true, 0f, 0f);
    public enum CompareOp { GREATER_THAN_OR_EQUAL }
}
