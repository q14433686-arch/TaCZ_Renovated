package com.tacz.guns.client.render.scope;
public class ScopeMaskRenderer {
    public static boolean now, last;
    public static boolean hasMaskThisFrame() { return now; }
    public static boolean hadMaskLastFrame() { return last; }
}
