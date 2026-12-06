package com.tacz.guns.util.time;

/**
 * 【隔离测试桩】可控时钟，供 {@code sister-client-animation} 与 {@code sister-client-actions}
 * 两个空 classpath 的编译任务注入时间。
 *
 * <p>为什么有两个类：本仓 26.2 的动画代码沿用 {@link ClientGunTime} 这个名字（26.3 才统一成
 * {@code GunTime}），而粒子/枪口这些从 26.3 移植过来的代码用的是 {@code GunTime}。隔离源集里
 * 两者都要能解析，所以 {@code GunTime} 是一个只做转发的薄壳，时间状态只有本类这一份
 * （测试改的是 {@code now / paused / generation}，两边必须看到同一个值）。</p>
 *
 * <p>这不是生产实现：真实 {@code ClientGunTime} 委托给 {@code GunTime}，且毫秒值从墙钟附近
 * 起步；这里从 1_000_000 开始，纯粹为了让断言里的数字好读。</p>
 */
public final class ClientGunTime {
    public static long now = 1_000_000, generation;
    public static boolean paused;

    private ClientGunTime() {
    }

    public static long nowMillis() { return now; }

    public static long nowNanos() { return now * 1_000_000; }

    public static long epoch() { return generation; }

    public static boolean shouldTick() { return !paused; }

    public static void setPaused(boolean value) { paused = value; }

    public static void invalidateEpoch() { generation++; }

    public static void resetEpoch() { generation++; paused = false; }

    public static void advance(long millis) { if (!paused) now += millis; }
}
