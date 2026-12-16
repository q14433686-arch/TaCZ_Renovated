package com.tacz.guns.client.input;
public final class AimKey {
    public static boolean down; public static int presses;
    public static void setControllerAimDown(boolean value) { down = value; }
    public static boolean onAimControllerPress(boolean value) { if (value) presses++; return value; }
}
