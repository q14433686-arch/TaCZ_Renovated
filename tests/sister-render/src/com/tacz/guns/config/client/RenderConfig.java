package com.tacz.guns.config.client;

public final class RenderConfig {
    public static final Setting GUN_LOD_RENDER_DISTANCE = new Setting();
    public static final class Setting {
        public int distance;
        public int get() { return distance; }
    }
}
