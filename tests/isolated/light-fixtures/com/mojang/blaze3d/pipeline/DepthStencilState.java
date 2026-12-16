package com.mojang.blaze3d.pipeline;
import com.mojang.blaze3d.platform.CompareOp; public record DepthStencilState(CompareOp comparison, boolean write) {}
