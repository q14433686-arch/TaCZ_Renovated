package com.tacz.guns.client.input;
public final class ZoomKey {
    public static int presses;
    public static boolean onZoomControllerPress(boolean value) { if (value) presses++; return value; }
}
