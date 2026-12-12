package com.tacz.guns.compat.iris;
public final class IrisCompat {
    public static boolean pack;
    public static int queries;
    public static boolean isUsingRenderPack() { queries++; return pack; }
}
