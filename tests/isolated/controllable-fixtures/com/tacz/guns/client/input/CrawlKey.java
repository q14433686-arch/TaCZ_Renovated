package com.tacz.guns.client.input;
public final class CrawlKey {
    public static boolean down; public static int presses;
    public static void setControllerDown(boolean value) { down = value; }
    public static boolean onCrawlControllerPress(boolean value) { if (value) presses++; return value; }
}
