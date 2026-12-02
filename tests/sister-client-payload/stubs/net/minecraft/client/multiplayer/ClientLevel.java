package net.minecraft.client.multiplayer;

import net.minecraft.core.HolderLookup;

/**
 * 26.2 的 {@code Minecraft#level} 静态类型是 {@code ClientLevel}（不是 {@code Level}）。
 * 夹具原先直接塞 {@code Level}，生产里 {@code level.registryAccess()} 的返回值就退化成
 * {@code Object}，连带 {@code HolderLookup.Provider} 那一行也编不过。
 */
public class ClientLevel extends net.minecraft.world.level.Level {
    @Override
    public HolderLookup.Provider registryAccess() { return new HolderLookup.Provider(); }
}
