package cn.sh1rocu.tacz.compat.meshloader.config;
public class MeshyConfig {
    public static final Flag GPU_WORLD = new Flag();
    public static class Flag { public boolean value = true; public boolean get() { return value; } }
}
