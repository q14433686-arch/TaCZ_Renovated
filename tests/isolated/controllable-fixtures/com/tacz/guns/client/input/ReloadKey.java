package com.tacz.guns.client.input;
public final class ReloadKey {
    public static int presses;
    public static boolean onReloadControllerPress(boolean value) { if (value) presses++; return value; }
}
