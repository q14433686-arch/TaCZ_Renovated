package com.tacz.guns.util.time;
/** Test double: animation timing follows the same controllable clock as ClientGunTime in the harness. */
public final class GunTime {
    private GunTime() {}
    public static long nowNanos() { return ClientGunTime.nowNanos(); }
    public static long nowMillis() { return ClientGunTime.nowMillis(); }
    public static boolean shouldTick() { return ClientGunTime.shouldTick(); }
    public static long epoch() { return ClientGunTime.epoch(); }
    public static void setPaused(boolean value) { ClientGunTime.setPaused(value); }
    public static void resetEpoch() { ClientGunTime.resetEpoch(); }
    public static void invalidateEpoch() { ClientGunTime.invalidateEpoch(); }
    public static boolean isWithin(long timestamp, long durationMillis) {
        long elapsed = nowMillis() - timestamp;
        return timestamp >= 0 && elapsed >= 0 && elapsed < durationMillis;
    }
    public static boolean hasElapsed(long timestamp, long durationMillis) {
        return timestamp >= 0 && nowMillis() - timestamp >= durationMillis;
    }
}
