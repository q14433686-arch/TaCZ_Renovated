package com.tacz.guns.util.time;
public final class ClientGunTime {
    public static long now = 1_000_000, generation;
    public static boolean paused;
    public static long nowMillis() { return now; }
    public static long nowNanos() { return now * 1_000_000; }
    public static long epoch() { return generation; }
    public static boolean shouldTick() { return !paused; }
    public static void setPaused(boolean value) { paused = value; }
    public static void invalidateEpoch() { generation++; }
    public static void resetEpoch() { generation++; paused = false; }
    public static void advance(long millis) { if (!paused) now += millis; }
}
