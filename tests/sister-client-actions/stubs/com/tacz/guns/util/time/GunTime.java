package com.tacz.guns.util.time;
/** Test double: production GunTime follows the same deterministic clock as ClientGunTime in this harness. */
public final class GunTime {
    private GunTime() {}
    public static long nowNanos() { return ClientGunTime.nowNanos(); }
    public static long nowMillis() { return ClientGunTime.nowMillis(); }
    public static boolean shouldTick() { return ClientGunTime.shouldTick(); }
    public static long epoch() { return ClientGunTime.epoch(); }
    // Production keeps GunTime and ClientGunTime in lockstep; ClientGunTime already owns the stub state.
    public static void setPaused(boolean value) { }
    public static void resetEpoch() { }
    public static void invalidateEpoch() { }
    public static boolean isWithin(long timestamp, long durationMillis) {
        long elapsed = nowMillis() - timestamp;
        return timestamp >= 0 && elapsed >= 0 && elapsed < durationMillis;
    }
    public static boolean hasElapsed(long timestamp, long durationMillis) {
        return timestamp >= 0 && nowMillis() - timestamp >= durationMillis;
    }
}
