package com.mojang.blaze3d.textures;

import org.joml.Vector4f;

public final class GpuTexture {
    public boolean closed;
    public Vector4f clearColor;
    public void close() { closed = true; }
}
