package com.tacz.guns.entity.shooter;

import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.item.IGun;
import net.minecraft.resources.Identifier;
import com.tacz.guns.resource.modifier.AttachmentCacheProperty;
import net.minecraft.world.item.ItemStack;
import org.luaj.vm2.LuaValue;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.function.Supplier;

public class ShooterDataHolder {
    /**
     * 基时间戳，用于一些需要精密计算时间的场景。目前只有 shoot 使用。
     */
    public long baseTimestamp = System.currentTimeMillis();
    /**
     * 射击时间戳，射击成功时更新，单位 ms。
     * 用于计算射击的冷却时间。
     */
    public long shootTimestamp = -1L;
    public long lastShootTimestamp = -1L;
    // After a clock re-sync or script adjustment a genuine shot's relative timestamp
    // can be negative, including -1. Flags distinguish it from the legacy reset sentinel.
    private boolean shotRecorded;
    private boolean previousShotRecorded;

    /** A script can adjust a valid offset below zero, even to the old -1 sentinel. */
    public boolean hasRecordedShot() {
        // Preserve compatibility with code that directly assigns a nonnegative public field.
        return shotRecorded || shootTimestamp >= 0;
    }

    /** Record a successful shot in the current wire-clock domain. */
    public void recordShot(long timestamp) {
        previousShotRecorded = hasRecordedShot();
        lastShootTimestamp = shootTimestamp;
        shootTimestamp = timestamp;
        shotRecorded = true;
    }

    /**
     * Change the wire-clock base without moving accepted shots in wall-clock time.
     * Public offsets remain relative to the public base, including after repeated syncs.
     * A reset sentinel is not a shot and must not be rebased.
     */
    public void rebaseTimestamp(long newBase) {
        long delta = baseTimestamp - newBase;
        if (hasRecordedShot()) {
            shootTimestamp += delta;
            shotRecorded = true;
        }
        if (previousShotRecorded || lastShootTimestamp >= 0) {
            lastShootTimestamp += delta;
            previousShotRecorded = true;
        }
        baseTimestamp = newBase;
    }

    /** Elapsed time from the last shot to a timestamp in the current wire clock. */
    public long elapsedSinceShot(long timestamp) {
        return timestamp - shootTimestamp;
    }

    /** Last accepted shot's server-clock timestamp; call only when {@link #hasRecordedShot()}. */
    public long getShootTimestampMillis() {
        return baseTimestamp + shootTimestamp;
    }

    /** Preserve the existing no-previous-shot sentinel semantics of the script API. */
    public long getLastShootTimestampMillis() {
        return baseTimestamp + lastShootTimestamp;
    }

    /**
     * 近战时间戳，按下刺刀按键时更新，单位 ms
     * 用于计算射击的冷却时间
     */
    public long meleeTimestamp = -1L;
    /**
     * 近战有前摇，这个就是用于前摇的计数器
     * > 0 时：开始前摇计数，每 tick 减一
     * == 0 时：执行刺刀近战
     * < 0 时，默认情况，什么也不做
     */
    public int meleePrepTickCount = -1;
    /**
     * 切枪时间戳，在切枪开始时更新，单位 ms。
     * 用于计算切枪进度。切枪进度完成后，才能进行各种操作。
     */
    public long drawTimestamp = -1L;
    /**
     * 拉栓时间戳，在拉栓开始时更新，单位 ms。
     */
    public long boltTimestamp = -1;
    public boolean isBolting = false;
    /**
     * 瞄准的进度，范围 0 ~ 1
     */
    public float aimingProgress = 0;
    /**
     * 瞄准时间戳，在每个 tick 更新，单位 ms。
     * 用于在每个 tick 计算: 距离上一次更新 aimingProgress 的时长，并依此计算 aimingProgress 的增量。
     */
    public long aimingTimestamp = -1L;
    /**
     * 为 true 时表示正在 执行瞄准 状态，aimingProgress 会在每个 tick 叠加，
     * 为 false 时表示正在 取消瞄准 状态，aimingProgress 会在每个 tick 递减。
     */
    public boolean isAiming = false;
    /**
     * 装弹时间戳，在开始装弹的瞬间更新，单位 ms。
     * 用于在每个 tick 计算: 从开始装弹 到 当前时间点 的时长，并依此计算出换弹的状态和冷却。
     */
    public long reloadTimestamp = -1;
    /**
     * 装填状态的缓存。会在每个 tick 进行更新。
     */
    @Nonnull
    public ReloadState.StateType reloadStateType = ReloadState.StateType.NOT_RELOADING;
    /**
     * 当前操作的枪械物品的 Supplier。在切枪时 (draw 方法) 更新。
     */
    @Nullable
    public Supplier<ItemStack> currentGunItem = null;
    /** draw 时确认的枪械 ID，拿来做简单检查 */
    @Nullable
    public Identifier currentGunId = null;
    /** 当前持枪期间的脚本发生异常后暂停执行，下一次初始化或 draw 时恢复。 */
    public boolean gunScriptFailed = false;
    // The supplier may follow the selected slot; retain the exact stack at bind time
    // so a same-ID replacement cannot inherit the previous stack's state.
    @Nullable
    private ItemStack drawnGunItem;
    // A redraw of the same stack must also invalidate outstanding Lua callbacks.
    private long drawGeneration;

    public long drawGeneration() { return drawGeneration; }

    @Nullable
    public ItemStack drawnGunItem() { return drawnGunItem; }

    public boolean isDrawnGunItem(@Nullable ItemStack stack) {
        return drawnGunItem != null && drawnGunItem == stack;
    }

    public void setCurrentGunItem(Supplier<ItemStack> gunItemSupplier) {
        currentGunItem = gunItemSupplier;
        ItemStack stack = gunItemSupplier.get();
        drawnGunItem = stack;
        IGun gun = IGun.getIGunOrNull(stack);
        currentGunId = gun == null ? null : gun.getGunId(stack);
    }

    /** 中止旧枪操作，不调用可能已经属于新枪的脚本，也不重置射击冷却。 */
    public void cancelGunScriptState() {
        reloadTimestamp = -1;
        reloadStateType = ReloadState.StateType.NOT_RELOADING;
        boltTimestamp = -1;
        isBolting = false;
        meleePrepTickCount = -1;
        scriptData = null;
    }
    /**
     * 缓存当前枪械的收枪时间，以确保下一次切枪的时候使用此时间计算收枪。
     * 此数值不会因 tacz$CurrentGunItem 提供的 ItemStack 改变而改变，因此应当在恰当的时机调用 updatePutAwayTime() 进行更新。
     */
    public float currentPutAwayTimeS = 0;
    /**
     * 与疾跑相关的参数，开镜时会阻止疾跑
     */
    public float sprintTimeS = 0;
    public long sprintTimestamp = -1;
    /**
     * 用来记录子弹击退能力，负数表示使用原版击退
     */
    public double knockbackStrength = -1;
    /**
     * 记录射击数，用以判定曳光弹
     */
    public int shootCount = 0;
    public float chargeProgress = 0f;
    /**
     * 是否处于趴下状态
     */
    public boolean isCrawling = false;
    /**
     * 用于缓存 lua 脚本的数据
     */
    @Nullable
    public LuaValue scriptData = null;

    public long heatTimestamp = -1;
    /**
     * 配件修改过的各种属性缓存
     */
    @Nullable
    public AttachmentCacheProperty cacheProperty = null;

    public void initialData() {
        // 重置各个状态
        shootTimestamp = -1;
        shotRecorded = false;
        meleeTimestamp = -1;
        meleePrepTickCount = -1;
        isAiming = false;
        aimingProgress = 0;
        reloadTimestamp = -1;
        reloadStateType = ReloadState.StateType.NOT_RELOADING;
        sprintTimestamp = -1;
        sprintTimeS = 0;
        boltTimestamp = -1;
        isBolting = false;
        shootCount = 0;
        chargeProgress = 0f;
        scriptData = null;
        heatTimestamp = -1;
        ++drawGeneration;
        drawnGunItem = null;
        currentGunId = null;
        gunScriptFailed = false;
    }
}
