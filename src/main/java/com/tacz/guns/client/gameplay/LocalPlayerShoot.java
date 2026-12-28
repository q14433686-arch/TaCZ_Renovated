package com.tacz.guns.client.gameplay;

import com.tacz.guns.util.time.ClientGunTime;
import com.tacz.guns.api.LogicalSide;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.client.animation.statemachine.AnimationStateMachine;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.entity.ShootResult;
import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.event.common.GunFirePostEvent;
import com.tacz.guns.api.event.common.GunShootEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.client.animation.statemachine.GunAnimationConstant;
import com.tacz.guns.client.event.ClientGunTimeLifecycle;
import com.tacz.guns.client.resource.GunDisplayInstance;
import com.tacz.guns.client.resource.index.ClientGunIndex;
import com.tacz.guns.client.sound.SoundPlayManager;
import com.tacz.guns.network.message.ClientMessagePlayerShoot;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.modifier.AttachmentCacheProperty;
import com.tacz.guns.resource.modifier.custom.SilenceModifier;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.tacz.guns.resource.pojo.data.gun.ChargeData;
import com.tacz.guns.resource.pojo.data.gun.ChargeType;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import com.tacz.guns.sound.SoundManager;
import it.unimi.dsi.fastutil.Pair;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;

public class LocalPlayerShoot {
    private static final Predicate<IGunOperator> SHOOT_LOCKED_CONDITION = LocalPlayerShoot::isShootLockActive;
    private final LocalPlayerDataHolder data;
    private final LocalPlayer player;

    public LocalPlayerShoot(LocalPlayerDataHolder data, LocalPlayer player) {
        this.data = data;
        this.player = player;
    }

    /**
     * Stable target for the shoot state-lock predicate.
     */
    protected static boolean isShootLockActive(IGunOperator operator) {
        return operator.getSynShootCoolDown() > 0;
    }

    /**
     * Preserves the identity-based distinction between the shoot lock and other action locks.
     */
    protected boolean isShootLockCondition(Predicate<IGunOperator> condition) {
        return condition == SHOOT_LOCKED_CONDITION;
    }

    public boolean chargeShoot(boolean isCharging) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != player || client.level == null || ClientGunTimeLifecycle.isWorldEnding(client)
                || player.isDeadOrDying() || !ClientGunTime.shouldTick() || client.isPaused()) {
            return false;
        }
        // 因为开火冷却检测用了特别定制的方法，所以不检查状态锁，而是手动检查是否换弹、切枪
        IGunOperator gunOperator = IGunOperator.fromLivingEntity(player);
        ItemStack mainHandItem = player.getMainHandItem();
        // 暂定为只有主手能开枪
        if (!(mainHandItem.getItem() instanceof IGun iGun)) {
            data.chargeProgress = 0f;
            return false;
        }
        Identifier gunId = iGun.getGunId(mainHandItem);
        Optional<ClientGunIndex> gunIndexOptional = TimelessAPI.getClientGunIndex(gunId);
        GunDisplayInstance display = TimelessAPI.getGunDisplay(mainHandItem).orElse(null);
        if (gunIndexOptional.isEmpty() || display == null) {
            return false;
        }
        ClientGunIndex gunIndex = gunIndexOptional.get();
        GunData gunData = gunIndex.getGunData();
        FireMode fireMode = iGun.getFireMode(mainHandItem);

        ChargeData chargeData = gunData.getChargeData(fireMode);
        if (chargeData == null) {
            return isCharging;
        }

        boolean canChargeDuringCooldown = chargeData.isChargeDuringCooldown() || calculateClientShootCooldown(iGun, mainHandItem, gunData) < 50;
        boolean canCharge = canChargeDuringCooldown && validateClientShoot(iGun, gunOperator, gunIndex, mainHandItem, display, gunData, isCharging) == null;
        float chargeProgress = data.chargeProgress;
        ChargeType type = chargeData.getChargeType();

        if (type == ChargeType.AUTO) {
            if (isCharging && canCharge) {
                data.isCharging = true;
                data.chargeProgress = Math.min(chargeProgress + chargeData.getIncreasePerTick(), chargeData.getMaxCharge());
                return data.chargeProgress >= chargeData.getMaxCharge();
            } else {
                data.isCharging = false;
                data.chargeProgress = Math.max(chargeProgress - chargeData.getDecreasePerTick(), 0f);
            }
        } else if (type == ChargeType.HOLD) {
            if (isCharging && canCharge) {
                data.isCharging = true;
                data.chargeProgress = Math.min(chargeProgress + chargeData.getIncreasePerTick(), chargeData.getMaxCharge());
            } else {
                if (canChargeDuringCooldown && chargeProgress >= chargeData.getFireThreshold()) {
                    return true;
                }
                data.isCharging = false;
                data.chargeProgress = Math.max(chargeProgress - chargeData.getDecreasePerTick(), 0f);
            }
        } else if (type == ChargeType.DELAY) {
            if ((isCharging || chargeProgress > 0) && canCharge) {
                data.isCharging = true;
                data.chargeProgress = Math.min(chargeProgress + chargeData.getIncreasePerTick(), chargeData.getMaxCharge());
                return data.chargeProgress >= chargeData.getMaxCharge();
            } else {
                data.isCharging = false;
                data.chargeProgress = Math.max(chargeProgress - chargeData.getDecreasePerTick(), 0f);
            }
        }
        return false;
    }

    public ShootResult shoot() {
        Minecraft client = Minecraft.getInstance();
        if (client.player != player || client.level == null || ClientGunTimeLifecycle.isWorldEnding(client)
                || player.isDeadOrDying() || !ClientGunTime.shouldTick() || client.isPaused()) {
            return ShootResult.COOL_DOWN;
        }
        // 因为开火冷却检测用了特别定制的方法，所以不检查状态锁，而是手动检查是否换弹、切枪
        IGunOperator gunOperator = IGunOperator.fromLivingEntity(player);
        ItemStack mainHandItem = player.getMainHandItem();
        // 暂定为只有主手能开枪
        if (!(mainHandItem.getItem() instanceof IGun iGun)) {
            return ShootResult.NOT_GUN;
        }
        Identifier gunId = iGun.getGunId(mainHandItem);
        Optional<ClientGunIndex> gunIndexOptional = TimelessAPI.getClientGunIndex(gunId);
        GunDisplayInstance display = TimelessAPI.getGunDisplay(mainHandItem).orElse(null);
        if (gunIndexOptional.isEmpty() || display == null) {
            return ShootResult.ID_NOT_EXIST;
        }
        ClientGunIndex gunIndex = gunIndexOptional.get();
        GunData gunData = gunIndex.getGunData();
        long coolDown = this.calculateClientShootCooldown(iGun, mainHandItem, gunData);

        // 如果上一次异步开火的效果还未执行，则直接返回，等待异步开火效果执行
        if (!data.isShootRecorded) {
            if (data.hasPendingShoot()) {
                return ShootResult.COOL_DOWN;
            }
            // Recover if the executor rejected a wake before it reached the client thread.
            data.isShootRecorded = true;
        }
        // 如果状态锁正在准备锁定，且不是开火的状态锁，则不允许开火(主要用于防止切枪后开火动作覆盖切枪动作)
        if (data.clientStateLock && data.lockedCondition != null && !isShootLockCondition(data.lockedCondition)) {
            data.isShootRecorded = true;
            // 因为这块主要目的是防止切枪后开火动作覆盖切枪动作，返回 IS_DRAWING
            return ShootResult.IS_DRAWING;
        }

        // Never overlap two BURST groups: the first beat resets isShootRecorded while later beats remain pending.
        if (iGun.getFireMode(mainHandItem) == FireMode.BURST && data.hasPendingShoot()) {
            return ShootResult.COOL_DOWN;
        }
        // 如果射击冷却大于等于 1 tick (即 50 ms)，则不允许开火
        if (coolDown >= 50) {
            return ShootResult.COOL_DOWN;
        }

        // 基础检查
        ShootResult result = validateClientShoot(iGun, gunOperator, gunIndex, mainHandItem, display, gunData, true);
        if (result != null) {
            return result;
        }

        // 检查是否正在奔跑
        if (gunOperator.getSynSprintTime() > 0) {
            return ShootResult.IS_SPRINTING;
        }
        // 触发开火事件
        var event = new GunShootEvent(player, mainHandItem, LogicalSide.CLIENT);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
        if (event.isCanceled()) {
            return ShootResult.FORGE_EVENT_CANCEL;
        }
        // 切换状态锁，不允许换弹、检视等行为进行。
        data.lockState(SHOOT_LOCKED_CONDITION);
        data.isShootRecorded = false;
        // 调用开火逻辑
        float finalChargeProgress = data.chargeProgress;
        try {
            this.scheduleClientShootCycle(display, iGun, mainHandItem, gunData, coolDown, finalChargeProgress);
        } catch (RuntimeException | Error failure) {
            data.isShootRecorded = true;
            throw failure;
        }

        FireMode fireMode = iGun.getFireMode(mainHandItem);
        ChargeData chargeData = gunData.getChargeData(fireMode);
        if (chargeData != null) {
            if (chargeData.getChargeType() == ChargeType.DELAY) {
                data.chargeProgress = 0f;
            } else {
                data.chargeProgress = Math.max(0f, data.chargeProgress - chargeData.getDecreaseOnFire());
            }
        }

        return ShootResult.SUCCESS;
    }

    /**
     * Stable client-side validation hook shared by charge prediction and firing.
     */
    protected @Nullable ShootResult validateClientShoot(IGun iGun, IGunOperator gunOperator, ClientGunIndex gunIndex, ItemStack mainHandItem,
                                           GunDisplayInstance display, GunData gunData, boolean playDrySound) {
        // 按钮冷却时间未到，防止点击按钮后误触开火
        // 默认设置为 50 ms
        if (ClientGunTime.nowMillis() - LocalPlayerDataHolder.clientClickButtonTimestamp < 50) {
            return ShootResult.COOL_DOWN;
        }

        // 检查是否正在换弹
        if (gunOperator.getSynReloadState().getStateType().isReloading()) {
            return ShootResult.IS_RELOADING;
        }
        // 检查是否正在切枪
        if (gunOperator.getSynDrawCoolDown() != 0) {
            return ShootResult.IS_DRAWING;
        }
        // 检查是否正在拉栓
        if (gunOperator.getSynIsBolting()) {
            return ShootResult.IS_BOLTING;
        }
        // 判断是否处于近战冷却时间
        if (gunOperator.getSynMeleeCoolDown() != 0) {
            return ShootResult.IS_MELEE;
        }
        // 判断子弹数
        Bolt boltType = gunIndex.getGunData().getBolt();
        // 是否为背包直读
        boolean useInventoryAmmo = iGun.useInventoryAmmo(mainHandItem);
        // 膛内是否有子弹
        boolean hasAmmoInBarrel = iGun.hasBulletInBarrel(mainHandItem) && boltType != Bolt.OPEN_BOLT;
        // 是否还有子弹 (创造模式是否消耗背包备弹)
        boolean hasInventoryAmmo = iGun.hasInventoryAmmo(player, mainHandItem, gunOperator.needCheckAmmo()) || hasAmmoInBarrel;
        int ammoCount = iGun.getCurrentAmmoCount(mainHandItem) + (hasAmmoInBarrel ? 1 : 0);
        // 判断没有子弹的条件 (背包直读且包内没子弹 / 非背包直读且总子弹数 < 1)
        boolean noAmmo = useInventoryAmmo && !hasInventoryAmmo ||
                !useInventoryAmmo && ammoCount < 1;
        if (noAmmo) {
            if (playDrySound) {
                SoundPlayManager.playDryFireSound(player, display);
            }
            return ShootResult.NO_AMMO;
        }
        //Handle Heat Data
        if (gunData.hasHeatData()) {
            if (iGun.isOverheatLocked(mainHandItem)) {
                if (playDrySound) {
                    SoundPlayManager.playDryFireSound(player, display);
                }
                return ShootResult.OVERHEATED;
            }
        }
        // 检查膛内子弹
        if (boltType == Bolt.MANUAL_ACTION && !hasAmmoInBarrel) {
            IClientPlayerGunOperator.fromLocalPlayer(player).bolt();
            return ShootResult.NEED_BOLT;
        }
        return null;
    }

    /**
     * Stable client-side hook for preparing and scheduling a burst cycle.
     */
    protected void scheduleClientShootCycle(GunDisplayInstance display, IGun iGun, ItemStack mainHandItem, GunData gunData, long delay, float chargeProgress) {
        FireMode fireMode = iGun.getFireMode(mainHandItem);
        boolean consumeAmmo = IGunOperator.fromLivingEntity(player).consumesAmmoOrNot();
        boolean hasAmmoInBarrel = iGun.hasBulletInBarrel(mainHandItem) && gunData.getBolt() != Bolt.OPEN_BOLT;
        int burstSize = fireMode == FireMode.BURST ? Math.max(1, gunData.getBurstData().getCount()) : 1;
        // Inventory-fed guns must not depend on the HUD mutating their ItemStack first.
        int magazine = iGun.useInventoryAmmo(mainHandItem)
                ? ClientAmmoCount.getForPrediction(player, mainHandItem, iGun, burstSize)
                : iGun.getCurrentAmmoCount(mainHandItem);
        int maxCount = consumeAmmo
                ? (int) Math.min(burstSize, (long) Math.max(0, magazine) + (hasAmmoInBarrel ? 1 : 0))
                : burstSize;
        long period = fireMode == FireMode.BURST ? Math.max(1, gunData.getBurstShootInterval()) : 1;
        long poll = fireMode == FireMode.BURST ? Math.min(period, 16) : 16;
        AtomicInteger count = new AtomicInteger();
        Minecraft client = Minecraft.getInstance();
        var level = client.level;
        var connection = client.getConnection();
        var gunId = iGun.getGunId(mainHandItem);
        var displayId = iGun.getGunDisplayId(mainHandItem);
        int slot = player.getInventory().getSelectedSlot();
        long epoch = ClientGunTime.epoch();
        long nowInit = ClientGunTime.nowMillis();
        long initialDelay = Math.max(0L, delay);
        if (fireMode == FireMode.BURST && data.lastClientShotEffectTime >= 0L) {
            long minBoundary = Math.max(16L, period);
            long sinceLastEffect = nowInit - data.lastClientShotEffectTime;
            if (sinceLastEffect >= 0L && sinceLastEffect < minBoundary) {
                initialDelay = Math.max(initialDelay, minBoundary - sinceLastEffect);
            }
        }
        long[] due = {nowInit + initialDelay};
        data.shots.start(data.scheduler, client, initialDelay, poll, () -> {
            ItemStack held = player.getMainHandItem();
            if (epoch != ClientGunTime.epoch() || client.player != player || client.level != level
                    || ClientGunTimeLifecycle.isWorldEnding(client)
                    || connection == null || client.getConnection() != connection || player.isDeadOrDying()
                    || slot != player.getInventory().getSelectedSlot() || held.getItem() != iGun
                    || !gunId.equals(iGun.getGunId(held)) || !displayId.equals(iGun.getGunDisplayId(held))
                    || data.clientStateLock && data.lockedCondition != null && !isShootLockCondition(data.lockedCondition)) {
                if (count.get() == 0) {
                    data.isShootRecorded = true;
                }
                return false;
            }
            long now = ClientGunTime.nowMillis();
            if (!ClientGunTime.shouldTick() || client.isPaused() || now < due[0]) {
                return true;
            }
            try {
                runClientShootCycle(display, iGun, held, gunData, count, maxCount, chargeProgress);
            } catch (RuntimeException | Error failure) {
                if (count.get() == 0) {
                    data.isShootRecorded = true;
                }
                throw failure;
            }
            // Keep fixed phase for small jitter (<25% period); when late, never schedule the next beat
            // closer than 0.75*period to the beat that just played. Prevents phase-skip drift and double-shots.
            due[0] = Math.max(due[0] + period, now + Math.max(16L, (period * 3L) / 4L));
            return count.get() < maxCount;
        });
    }

    /**
     * Stable hook for one execution of the client burst scheduler.
     */
    protected void runClientShootCycle(GunDisplayInstance display, IGun iGun, ItemStack mainHandItem, GunData gunData,
                                       AtomicInteger count, int maxCount, float chargeProgress) {
        if (count.get() == 0) {
            data.isShootRecorded = true;
        }
        if (count.get() >= maxCount || player.isDeadOrDying()
                || gunData.hasHeatData() && iGun.isOverheatLocked(mainHandItem)) {
            count.set(maxCount);
            return;
        }

        if (count.get() == 0) {
            if (data.clientStateLock && data.lockedCondition != null && !isShootLockCondition(data.lockedCondition)) {
                count.set(maxCount);
                return;
            }
            // The established wire protocol is based on wall-clock elapsed time, not the
            // client's pause-aware visual clock. This remains compatible with older servers.
            if (LocalPlayerDataHolder.clientBaseTimestamp < 0) {
                count.set(maxCount);
                return;
            }
            data.clientLastShootTimestamp = data.clientShootTimestamp;
            data.clientShootTimestamp = ClientGunTime.nowMillis();
            long wireTimestamp = System.currentTimeMillis() - LocalPlayerDataHolder.clientBaseTimestamp;
            ClientPacketDistributor.sendToServer(new ClientMessagePlayerShoot(wireTimestamp, chargeProgress));
        }

        // The entire step, including events, network send, animation and sound, is on the client thread.
        applyClientFireEffects(display, mainHandItem, gunData);
        data.lastClientShotEffectTime = ClientGunTime.nowMillis();
        count.incrementAndGet();
    }

    /**
     * Stable hook for the main-thread animation, event and sound effects of a client shot.
     */
    protected void applyClientFireEffects(GunDisplayInstance display, ItemStack mainHandItem, GunData gunData) {
        // 触发击发事件
        var event = new GunFireEvent(player, mainHandItem, LogicalSide.CLIENT);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
        boolean fire = !event.isCanceled();
        if (fire) {
            // 动画和声音循环播放
            AnimationStateMachine<?> animationStateMachine = display.getAnimationStateMachine();
            if (animationStateMachine != null) {
                animationStateMachine.trigger(GunAnimationConstant.INPUT_SHOOT);
            }
            // 获取消音
            final boolean useSilenceSound = this.useSilenceSound();
            // 开火需要打断检视
            SoundPlayManager.stopPlayGunSound(display, SoundManager.INSPECT_SOUND);
            if (useSilenceSound) {
                SoundPlayManager.playSilenceSound(player, display, gunData);
            } else {
                SoundPlayManager.playShootSound(player, display, gunData);
            }
            // 1.2.0：动画与声音之后发布击发后事件（不可取消）。26.2 的 epoch/连接/显示实例/
            // 状态锁守卫全部保留在调度层（runClientShootCycle 的外层回调），此处只是追加发布。
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new GunFirePostEvent(player, mainHandItem, LogicalSide.CLIENT));
        }
    }

    /**
     * Stable client-side decision hook for selecting suppressed fire audio.
     */
    protected boolean useSilenceSound() {
        AttachmentCacheProperty cacheProperty = IGunOperator.fromLivingEntity(player).getCacheProperty();
        if (cacheProperty != null) {
            Pair<Integer, Boolean> silence = cacheProperty.getCache(SilenceModifier.ID);
            return silence.right();
        }
        return false;
    }

    /**
     * Stable client-side cooldown calculation hook.
     */
    protected long calculateClientShootCooldown(IGun iGun, ItemStack mainHandItem, GunData gunData) {
        FireMode fireMode = iGun.getFireMode(mainHandItem);
        long coolDown;
        if (fireMode == FireMode.BURST) {
            coolDown = (long) (gunData.getBurstData().getMinInterval() * 1000f) - (ClientGunTime.nowMillis() - data.clientShootTimestamp);
        } else {
            coolDown = gunData.getShootInterval(this.player, fireMode, mainHandItem) - (ClientGunTime.nowMillis() - data.clientShootTimestamp);
        }
        return Math.max(coolDown, 0);
    }

    public long getClientShootCoolDown() {
        ItemStack mainHandItem = player.getMainHandItem();
        IGun iGun = IGun.getIGunOrNull(mainHandItem);
        if (iGun == null) {
            return -1;
        }
        Identifier gunId = iGun.getGunId(mainHandItem);
        Optional<CommonGunIndex> gunIndexOptional = TimelessAPI.getCommonGunIndex(gunId);
        return gunIndexOptional.map(commonGunIndex -> calculateClientShootCooldown(iGun, mainHandItem, commonGunIndex.getGunData())).orElse(-1L);
    }
}
