package net.neoforged.neoforge.client;

import net.minecraft.world.item.CreativeModeTab;

/**
 * NeoForge 26.2 的索引键工厂：创造屏按 tab 取 name/tag 两个 key。
 * 夹具替身只需要两个稳定对象（同一 tab 每次调用必须给出相同 key）。
 */
public final class CreativeModeTabSearchRegistry {
    private CreativeModeTabSearchRegistry() { }

    public static Object getNameSearchKey(CreativeModeTab tab) {
        return "names@" + System.identityHashCode(tab);
    }

    public static Object getTagSearchKey(CreativeModeTab tab) {
        return "tags@" + System.identityHashCode(tab);
    }
}
