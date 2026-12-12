package com.tacz.guns.client.input;
public final class FireSelectKey {
    public static int presses;
    public static boolean onFireSelectControllerPress(boolean value) { if (value) presses++; return value; }
}
