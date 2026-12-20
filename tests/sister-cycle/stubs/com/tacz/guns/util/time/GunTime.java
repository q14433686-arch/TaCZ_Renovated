package com.tacz.guns.util.time;
/** Deterministic scheduler double; not the production pause/event hook. */
public final class GunTime {
    public static long now, generation;
    public static boolean running = true;
    public static long nowMillis() { return now; }
    public static long epoch() { return generation; }
    public static boolean shouldTick() { return running; }
    public static void resetForTest() { now = generation = 0; running = true; }
}
