package com.mojang.renderpearl.api.textures;
public class GpuTexture {
    public static final int USAGE_TEXTURE_BINDING = 1;
    public boolean closed;
    public int usage = USAGE_TEXTURE_BINDING;
    public boolean isClosed() { return closed; }
    public int usage() { return usage; }
}
