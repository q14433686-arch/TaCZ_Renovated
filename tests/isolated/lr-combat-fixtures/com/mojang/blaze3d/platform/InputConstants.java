package com.mojang.blaze3d.platform;
public final class InputConstants {
 // Minecraft 26.3's SDL input constants (not the pre-26.3 GLFW values).
 public static final int PRESS=1, RELEASE=0, REPEAT=-1;
 public static final int MOUSE_BUTTON_LEFT=1, MOUSE_BUTTON_MIDDLE=2, MOUSE_BUTTON_RIGHT=3;
 public enum Type {MOUSE,KEYBOARD; public Key getOrCreate(int code){return new Key(this,code);}}
 public record Key(Type type,int value) {}
}
