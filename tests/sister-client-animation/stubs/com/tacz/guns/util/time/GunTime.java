package com.tacz.guns.util.time;

/**
 * 【隔离测试桩】本仓 26.2 的动画代码里有几处（PerlinNoise、ObjectAnimationRunner 等）
 * 沿用 26.3 的 {@code GunTime} 名字。该动画编译任务 classpath 为空，因此需要一个能解析的形态。
 *
 * <p><b>纯转发</b>：状态全部落在 {@link ClientGunTime} 桩上（测试改的就是那边的
 * {@code now / paused / generation}），两个名字必须看到同一个时钟，否则断言会静默失真。
 * 不要在这里加第二份时间状态。</p>
 */
public final class GunTime {
    private GunTime() {
    }

    public static long nowNanos() { return ClientGunTime.nowNanos(); }

    public static long nowMillis() { return ClientGunTime.nowMillis(); }

    public static boolean shouldTick() { return ClientGunTime.shouldTick(); }

    public static long epoch() { return ClientGunTime.epoch(); }

    public static void setPaused(boolean value) { ClientGunTime.setPaused(value); }

    public static void resetEpoch() { ClientGunTime.resetEpoch(); }

    public static void nextEpoch() { ClientGunTime.invalidateEpoch(); }
}
