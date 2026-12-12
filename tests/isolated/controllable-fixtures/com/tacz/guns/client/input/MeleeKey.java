package com.tacz.guns.client.input;
public final class MeleeKey {
    public static int presses;
    public static boolean onMeleeControllerPress(boolean value) { if (value) presses++; return value; }
}
