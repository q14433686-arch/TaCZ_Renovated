package com.mojang.blaze3d.textures;
// 26.2 line: texture types live in blaze3d.textures (26.3 moved them under renderpearl).
public class GpuTexture {
    public static final int USAGE_TEXTURE_BINDING = 1;
    public boolean closed;
    public int usage = USAGE_TEXTURE_BINDING;
    public boolean isClosed() { return closed; }
    public int usage() { return usage; }
}
