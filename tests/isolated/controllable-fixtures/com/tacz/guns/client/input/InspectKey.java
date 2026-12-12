package com.tacz.guns.client.input;
public final class InspectKey {
    public static int presses;
    public static boolean onInspectControllerPress(boolean value) { if (value) presses++; return value; }
}
