package com.tacz.guns.util.time;

import java.util.function.LongSupplier;

/**
 * Monotonic, pause-aware time for local gun actions and their visual effects.
 *
 * <p>This is deliberately <em>not</em> the shooting wire clock. Servers (including older
 * TaCZ versions) validate a wall-clock duration since their own synchronization point, so
 * the client must still send {@code System.currentTimeMillis() - clientBaseTimestamp}.
 * Nor may the integrated server use this client clock for its authoritative state.</p>
 *
 * <p>The millisecond value starts near the wall clock for the benefit of existing client
 * animation scripts, but is thereafter monotonic and excludes single-player pause time.
 * It is not a date and must never be persisted or compared with a different clock.</p>
 *
 * <p>【26.3 移植】26.3 把客户端/服务端两套时钟合并成 {@link GunTime}。本类保留为<b>可注入时钟</b>
 * 的客户端外观：静态方法全部委托给 {@link GunTime}，而内部的 {@link Clock} 仍可被隔离测试
 * 用固定 {@code LongSupplier} 构造（{@code tests/sister-time} 与
 * {@code tests/sister-client-animation} 都依赖这一点，且两者对"可控时钟"的需求不同，
 * 不能简单删掉）。新代码请直接用 {@link GunTime}。</p>
 */
public final class ClientGunTime {
    private ClientGunTime() {
    }

    /**
     * 客户端可控时钟的当前值（毫秒）。委托给 {@link GunTime}，但保留签名，
     * 因为 26.2 既有的 20 余处调用点用的就是这个符号。
     */

    public static long nowNanos() {
        return GunTime.nowNanos();
    }

    public static long nowMillis() {
        return GunTime.nowMillis();
    }

    public static boolean shouldTick() {
        return GunTime.shouldTick();
    }

    public static long epoch() {
        return GunTime.epoch();
    }

    /** Called on the client thread after Minecraft actually changes its pause state. */
    public static void setPaused(boolean paused) {
        GunTime.setPaused(paused);
    }

    /** Invalidate per-player work while retaining the current pause state. */
    public static void invalidateEpoch() {
        // 【语义】只递增 epoch、不动暂停（26.3 的 resetEpoch 会先解除暂停）。
        GunTime.nextEpoch();
    }

    /** End a client session, unpause and invalidate work without moving time backwards. */
    public static void resetEpoch() {
        GunTime.resetEpoch();
    }

    /**
     * 可注入时钟：仅供隔离测试用固定 {@code LongSupplier} 复现暂停/epoch 语义。
     * 生产路径请用 {@link GunTime}（本类静态方法已全部委托给它）。
     *
     * <p>【注意】本类不是 26.3 的实现；26.3 只有一个 {@code GunTime.Clock}。这里保留是因为
     * {@code sisterTimeTest} 与 {@code sisterClientAnimationPauseTest} 都用它注入可控时间，
     * 而两者需要的注入面不同（一个只测 Clock，一个还要改暂停/epoch 静态量）。</p>
     */
    public static final class Clock {
        private final LongSupplier nanos;
        private final long originNanos;
        private final long originMillis;
        private long pauseStarted;
        private long pausedNanos;
        private volatile boolean paused;
        private volatile long epoch;

        Clock(LongSupplier nanos, long originMillis) {
            this.nanos = nanos;
            this.originNanos = nanos.getAsLong();
            this.originMillis = originMillis;
        }

        private long elapsedNanos() {
            return (paused ? pauseStarted : nanos.getAsLong()) - originNanos - pausedNanos;
        }

        synchronized long nowNanos() {
            return elapsedNanos();
        }

        synchronized long nowMillis() {
            return originMillis + elapsedNanos() / 1_000_000L;
        }

        boolean isPaused() {
            return paused;
        }

        long epoch() {
            return epoch;
        }

        synchronized void setPaused(boolean value) {
            if (value == paused) {
                return;
            }
            long raw = nanos.getAsLong();
            if (value) {
                pauseStarted = raw;
            } else {
                pausedNanos += raw - pauseStarted;
            }
            paused = value;
        }

        synchronized void invalidateEpoch() {
            epoch++;
        }

        synchronized void resetEpoch() {
            setPaused(false);
            invalidateEpoch();
        }
    }
}
