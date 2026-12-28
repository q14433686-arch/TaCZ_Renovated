package com.tacz.guns.client.gameplay;

import com.tacz.guns.util.time.ClientGunTime;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.util.TaczThreads;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import com.tacz.guns.api.item.IGun;

import javax.annotation.Nullable;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.function.Predicate;

public class LocalPlayerDataHolder {
    /**
     * 枪械操作的定时任务池（拔枪音效延时、连发节拍）。
     *
     * <p><b>必须是 daemon 池</b>：这里面只跑定时唤醒，枪械状态的读写由客户端线程完成，
     * 而且全仓没有任何 {@code shutdown()} 调用。原先用的是无参重载，
     * 也就是 {@code Executors.defaultThreadFactory()} —— 它<b>无条件</b>
     * {@code setDaemon(false)}，于是这两个线程会一直卡住 JVM 退出，
     * 15 秒后 {@code ClientShutdownWatchdog} 发一份崩溃报告。
     * 详见 {@link com.tacz.guns.util.TaczThreads}。
     */
    public static final ScheduledExecutorService SCHEDULED_EXECUTOR_SERVICE = createScheduler();

    private static ScheduledExecutorService createScheduler() {
        ScheduledThreadPoolExecutor executor = new ScheduledThreadPoolExecutor(2, TaczThreads.daemonFactory("tacz-gun-scheduler"));
        // A cancelled long put-away delay must not retain its old player until the delay expires.
        executor.setRemoveOnCancelPolicy(true);
        return executor;
    }
    /** Wall-clock sync point for the existing client/server shoot protocol. */
    public static long clientBaseTimestamp = -1L;
    final ClientActionTasks shots = new ClientActionTasks();
    /** Last client-side shot effect time on the gameplay clock, for cross-group spacing. */
    long lastClientShotEffectTime = -1L;
    final ClientActionTasks draws = new ClientActionTasks();
    private ItemStack cachedAmmoSnapshot = ItemStack.EMPTY;
    private ItemStack cachedAmmoLiveStack = ItemStack.EMPTY;
    private long cachedAmmoAt = -1;
    private int cachedAmmo;
    private int cachedInventoryVersion;
    private boolean cachedNeedAmmoCheck;

    int getCachedAmmoCount(ItemStack stack, IGun gun) {
        long now = ClientGunTime.nowMillis();
        int version = player.getInventory().getTimesChanged();
        boolean needsAmmo = IGunOperator.fromLivingEntity(player).needCheckAmmo();
        // Some inventory mutations do not call setChanged; the TTL bounds those cases.
        // The live identity detects switching to an equivalent different held stack, while
        // the snapshot also detects component changes made in place. Renderer copies are
        // canonicalized to the actual held stack by ClientAmmoCount.getCached.
        if (stack != cachedAmmoLiveStack || !ItemStack.matches(stack, cachedAmmoSnapshot)
                || version != cachedInventoryVersion || needsAmmo != cachedNeedAmmoCheck
                || cachedAmmoAt < 0 || now < cachedAmmoAt || now - cachedAmmoAt >= 50) {
            cachedAmmo = ClientAmmoCount.get(player, stack, gun);
            cachedAmmoLiveStack = stack;
            cachedAmmoSnapshot = stack.copy();
            cachedInventoryVersion = version;
            cachedNeedAmmoCheck = needsAmmo;
            cachedAmmoAt = now;
        }
        return cachedAmmo;
    }

    /** Cancel timers and invalidate any of their wakes already queued on the client thread. */
    public void cancelPendingActions() {
        hudShotEnvelope.clear();
        shots.cancelAll();
        draws.cancelAll();
        drawFuture = null;
        cachedAmmoSnapshot = ItemStack.EMPTY;
        cachedAmmoLiveStack = ItemStack.EMPTY;
        cachedAmmoAt = -1;
        isShootRecorded = true;
    }

    public boolean hasPendingShoot() {
        return shots.pending();
    }

    public void pollPendingShot() {
        // 每组第一发后 isShootRecorded 即恢复 true，后续几发仍需每帧轮询推进。
        shots.pollSingleShot();
    }

    /**
     * 上一个 tick 的瞄准进度，用于插值，范围 0 ~ 1
     */
    public static float oldAimingProgress = 0;
    /**
     * 点击按钮的时间戳，防止客户端点击按钮后误触开火
     */
    public static long clientClickButtonTimestamp = -1L;
    /**
     * 玩家对象
     */
    private final LocalPlayer player;
    final ScheduledExecutorService scheduler;
    /**
     * 与射击有关的几个变量
     */
    public volatile long clientShootTimestamp = -1L;
    public volatile long clientLastShootTimestamp = -1L;
    public volatile boolean isShootRecorded = true;
    public float chargeProgress = 0f;
    public boolean isCharging = false;
    /**
     * 这个状态锁表示：任意时刻，正在进行的枪械操作只能为一个。
     * 主要用于防止客户端操作表现效果重复执行。
     */
    public volatile boolean clientStateLock = false;
    /**
     * 用于标记 bolt 是否已经执行完成，防止因为客户端、服务端异步产生的数据不同步而造成的重复 bolt
     */
    public boolean isBolting = false;
    public final ShotEnvelope hudShotEnvelope = new ShotEnvelope();
    /** Locally accepted actions awaiting either synced state or the existing lock timeout. */
    public boolean clientReloadStarting = false;
    public boolean clientBoltStarting = false;
    /** Prevent the automatic reload tick from immediately undoing an intentional unload. */
    public boolean autoReloadSuppressed = false;
    /**
     * 瞄准的进度，范围 0 ~ 1
     */
    public float clientAimingProgress = 0;
    /**
     * 瞄准时间戳，单位 ms
     */
    public long clientAimingTimestamp = -1L;
    public boolean clientIsAiming = false;
    /**
     * 切枪时间戳，在切枪开始时更新，单位 ms。
     * 在客户端仅用于计算收枪动画的时长和过渡时长。
     */
    public long clientDrawTimestamp = -1L;
    /**
     * 异步切枪
     */
    @Nullable
    public ScheduledFuture<?> drawFuture = null;
    /**
     * 用于等待上锁的服务端响应
     */
    @Nullable
    public Predicate<IGunOperator> lockedCondition = null;
    /**
     * 计算上锁响应时间，不允许超过最大响应时间，避免死锁
     */
    public long lockTimestamp = -1;

    public LocalPlayerDataHolder(LocalPlayer player) {
        this(player, SCHEDULED_EXECUTOR_SERVICE);
    }

    LocalPlayerDataHolder(LocalPlayer player, ScheduledExecutorService scheduler) {
        this.player = player;
        this.scheduler = java.util.Objects.requireNonNull(scheduler);
    }

    private static final Predicate<IGunOperator> TIMED_LOCK = operator -> false;

    /** A short lock for instant actions which have no synchronized action state. */
    public void lockState() {
        lockState(TIMED_LOCK);
    }

    public boolean isTimedStateLocked() {
        return clientStateLock && lockedCondition == TIMED_LOCK;
    }

    /**
     * 锁上状态锁
     */
    public void lockState(@Nullable Predicate<IGunOperator> lockedCondition) {
        clientStateLock = true;
        lockTimestamp = ClientGunTime.nowMillis();
        this.lockedCondition = lockedCondition;
    }

    /**
     * 此方法每 tick 执行一次，判断是否应当释放状态锁。
     */
    public void tickStateLock() {
        IGunOperator gunOperator = IGunOperator.fromLivingEntity(player);
        ReloadState reloadState = gunOperator.getSynReloadState();
        // 如果还没完成上锁，则不能释放状态锁
        // 上锁允许的最大响应时间，毫秒
        long maxLockTime = 250;
        long lockTime = ClientGunTime.nowMillis() - lockTimestamp;
        if (lockTime < maxLockTime && lockedCondition != null && !lockedCondition.test(gunOperator)) {
            return;
        }
        lockedCondition = null;
        // A server may reject the predicted action; don't let an unacknowledged bolt
        // keep the new aim gate closed forever. isBolting still prevents auto-bolt spam.
        clientReloadStarting = false;
        clientBoltStarting = false;
        if (reloadState.getStateType().isReloading()) {
            return;
        }
        long shootCoolDown = gunOperator.getSynShootCoolDown();
        if (shootCoolDown > 0) {
            return;
        }
        if (gunOperator.getSynDrawCoolDown() > 0) {
            return;
        }
        if (gunOperator.getSynIsBolting()) {
            return;
        }
        if (gunOperator.getSynMeleeCoolDown() > 0) {
            return;
        }
        // 释放状态锁
        clientStateLock = false;
    }

    /**
     * 重生后各种参数的重置
     */
    public void reset() {
        cancelPendingActions();
        lockedCondition = null;
        lockTimestamp = -1;
        // 重置客户端的 shoot 时间戳
        clientShootTimestamp = -1;
        clientLastShootTimestamp = -1;
        clientDrawTimestamp = -1;
        clientAimingTimestamp = -1;
        chargeProgress = 0f;
        isCharging = false;
        // 重置客户端瞄准状态
        clientIsAiming = false;
        clientAimingProgress = 0;
        oldAimingProgress = 0;
        // 重置拉栓和尚未确认的操作
        isBolting = false;
        clientReloadStarting = false;
        clientBoltStarting = false;
        autoReloadSuppressed = false;
        // 打开状态锁
        clientStateLock = false;
    }
}
