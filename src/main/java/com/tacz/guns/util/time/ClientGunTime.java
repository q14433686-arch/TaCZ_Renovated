package com.tacz.guns.util.time;

/**
 * 【26.2 线收敛】本类现在是 {@link GunTime} 的兼容外观。
 *
 * <p>26.3 把本线原来的 {@code ClientGunTime}（客户端暂停感知时钟）与姊妹线
 * ({@code GunTime}) 合并成单一实现 {@link GunTime}：同一份 {@code Clock} 不再分客户端/服务端
 * 两套，暂停与 epoch 语义只写一次。26.2 里所有既有调用点（动画、HUD、改装、镜头、
 * 音效等 20 余处）保持原符号不变，行为由 {@code GunTime} 提供：</p>
 * <ul>
 *   <li>{@link GunTime#shouldTick()} == 旧的 {@code !CLOCK.isPaused()}；</li>
 *   <li>{@link GunTime#setPaused(boolean)} / {@link GunTime#resetEpoch()} 对应旧的
 *       {@code setPaused} / {@code resetEpoch}；</li>
 *   <li>毫秒值不再从墙上时间起步，而是从固定的 1e11 基准起算（旧注释里"从墙钟附近起步"的
 *       便利在 26.3 被明确放弃，见 {@code GunTime} 的注释）。本线据此同步。</li>
 * </ul>
 *
 * <p>保留本类而不是原地改名，是因为它是本线既有 API 面（供包与第三方脚本会按名引用），
 * 删除会让 26.2 的源码级兼容直接破裂。新代码请直接用 {@link GunTime}。</p>
 */
@Deprecated
public final class ClientGunTime {
    private ClientGunTime() {
    }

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

    public static void resetEpoch() {
        GunTime.resetEpoch();
    }

    /**
     * 【保留旧符号】26.2 既有调用点（如 {@code ClientGunTimeLifecycle#onClone}）用本方法在
     * 本地玩家克隆时丢弃过期的延迟工作，但**不得改动暂停状态**。
     *
     * <p>旧实现是 {@code CLOCK.invalidateEpoch()}，即只递增 epoch；26.3 的 {@link GunTime}
     * 把「重置」拆成 {@link GunTime#resetEpoch()}（先取消暂停再递增）与
     * {@link GunTime#nextEpoch()} 的普通递增。<b>这里必须映射到后者</b>：映射到
     * {@code resetEpoch} 会在玩家克隆（死亡重生、切维度）时偷偷解除暂停，
     * 与 26.2 行为不同。两者差异见 {@code docs/records/PHASE_A_SEMANTIC_PORT_20261206.md}。</p>
     */
    public static void invalidateEpoch() {
        GunTime.nextEpoch();
    }
}
