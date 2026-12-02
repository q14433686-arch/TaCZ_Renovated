package net.minecraft.client.gui;

import net.minecraft.client.gui.screens.Screen;

/**
 * 26.2 通过 {@code Minecraft#gui.screen()} 读当前界面（旧的 {@code minecraft.screen}
 * 字段已不在客户端主类上）。
 */
public class Gui {
    public Screen screen;
    public Screen screen() { return screen; }
}
