package com.mojang.blaze3d.pipeline;

/**
 * 26.4 pipeline type (com.mojang.blaze3d.pipeline.RenderPipeline). NeoForge 26.4 patches this exact file
 * (patches/com/mojang/blaze3d/pipeline/RenderPipeline.java.patch at ae37633eb). Iris bridging goes through
 * reflection (IrisCompat), so this stub only needs to satisfy compilation of IrisCompat / ShaderCompat.
 */
public class RenderPipeline { public String getLocation() { return "fixture"; } }
