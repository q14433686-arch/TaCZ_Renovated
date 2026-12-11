package com.tacz.guns.client.render.scope;
import com.mojang.blaze3d.pipeline.RenderTarget;
public class ScopeMaskTarget {
    public static RenderTarget target;
    public static RenderTarget current() { return target; }
}
