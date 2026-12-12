package com.tacz.guns.client.input;
public final class InteractKey {
    public static int presses;
    public static boolean onInteractControllerPress(boolean value) { if (value) presses++; return value; }
}
