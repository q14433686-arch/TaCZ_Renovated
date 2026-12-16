package com.tacz.guns.util.time;
/** Deterministic clock and resettable session epoch; this is not the production clock. */
public class GunTime {
    public static long now = 1000, generation = 1;
    public static long nowMillis() { return now; }
    public static long epoch() { return generation; }
}
