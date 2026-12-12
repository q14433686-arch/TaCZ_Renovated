package com.mojang.blaze3d.pipeline;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;

public final class TextureTarget extends RenderTarget {
    public static int allocations;
    public static boolean failNext;
    public static boolean failAfterTextureAllocation;
    public static boolean omitNextView;
    public static int throwOnNextViewRead;
    public static GpuTexture lastPartiallyAllocatedTexture;
    public static TextureTarget lastCreated;
    public boolean failDestroy;
    private final int throwOnViewRead;
    private int viewReads;

    public TextureTarget(String label, int width, int height, GpuFormat color, GpuFormat depth) {
        if (failNext) { failNext = false; throw new IllegalStateException("fixture allocation failure"); }
        allocations++;
        this.width = width;
        this.height = height;
        colorTexture = new GpuTexture();
        if (failAfterTextureAllocation) {
            failAfterTextureAllocation = false;
            lastPartiallyAllocatedTexture = colorTexture;
            throw new IllegalStateException("fixture failure after texture before view");
        }
        if (omitNextView) omitNextView = false;
        else colorTextureView = new GpuTextureView(colorTexture);
        throwOnViewRead = throwOnNextViewRead;
        throwOnNextViewRead = 0;
        lastCreated = this;
    }

    @Override public GpuTextureView getColorTextureView() {
        if (++viewReads == throwOnViewRead) throw new IllegalStateException("fixture view getter failure");
        return super.getColorTextureView();
    }

    @Override public void destroyBuffers() {
        if (failDestroy) throw new IllegalStateException("fixture destruction failure");
        super.destroyBuffers();
    }
}
