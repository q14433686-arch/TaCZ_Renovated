package com.tacz.guns.item;

import com.tacz.guns.entity.shooter.GunScriptGuard;

import com.tacz.guns.GunMod;
import com.tacz.guns.api.LogicalSide;
import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.GunProperties;
import com.tacz.guns.api.GunProperty;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.event.common.GunFireEvent;
import com.tacz.guns.api.event.common.GunFirePostEvent;
import com.tacz.guns.api.item.ammo.AmmoSourceRegistry;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.api.util.LuaEntityAccessor;
import com.tacz.guns.api.util.LuaNbtAccessor;
import com.tacz.guns.client.animation.statemachine.GunAnimationStateContext;
import com.tacz.guns.config.common.AmmoConfig;
import com.tacz.guns.entity.EntityKineticBullet;
import com.tacz.guns.entity.shooter.ShooterDataHolder;
import com.tacz.guns.network.NetworkHandler;
import com.tacz.guns.network.message.event.ServerMessageGunActionPost;
import com.tacz.guns.network.message.event.ServerMessageGunFire;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.modifier.AttachmentCacheProperty;
import com.tacz.guns.resource.modifier.custom.RecoilPushModifier;
import com.tacz.guns.resource.modifier.custom.SilenceModifier;
import com.tacz.guns.resource.pojo.data.gun.*;
import com.tacz.guns.sound.SoundManager;
import com.tacz.guns.util.AttachmentDataUtils;
import com.tacz.guns.util.CycleTaskHelper;
import it.unimi.dsi.fastutil.Pair;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaFunction;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.lib.jse.CoerceJavaToLua;

import java.util.Objects;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

@SuppressWarnings("unused")
public class ModernKineticGunScriptAPI {
    public static String MARKER = "ScriptAPI";

    private LivingEntity shooter;

    private ShooterDataHolder dataHolder;

    private long boundDraw = -1;

    private ItemStack itemStack;

    private AbstractGunItem abstractGunItem;

    private CommonGunIndex gunIndex;

    private Identifier gunId;

    private Identifier gunDisplayId;

    private Supplier<Float> pitchSupplier;

    private Supplier<Float> yawSupplier;

    private LuaNbtAccessor nbtUtil;

    private LuaEntityAccessor entityAccessor;

    private float shotDamageMultiplier = 1f;

    private float projectileSpeedMultiplier = 1f;

    /**
     * 获取玩家的属性缓存中缓存的值。
     * 请勿获取拥有复杂数据结构的属性值，该行为是未定义的。
     *
     * @param id 属性 id，请参阅 {@link GunProperties}
     * @return 属性的值
     * @author ChloePrime
     * @see com.tacz.guns.api.CacheModifiableByScript
     * @since 1.1.7
     */
    public LuaValue getCachedProperty(String id) {
        GunProperty<?> property = GunProperties.all().get(id);
        if (property == null) {
            throw new LuaError("unknown gun property: " + id);
        }
        AttachmentCacheProperty cache = IGunOperator.fromLivingEntity(shooter).getCacheProperty();
        if (cache == null) {
            return LuaValue.NIL;
        }
        return CoerceJavaToLua.coerce(cache.getCache(id));
    }

    /**
     * 执行一次完整的射击逻辑，会考虑玩家的状态(是否在瞄准、是否在移动、是否在匍匐等)、配件数值影响、多弹丸散射、连发，播放开火音效、
     *
     * @param consumeAmmo 本次射击是否消耗弹药
     */
    public void shootOnce(boolean consumeAmmo) {
        GunData gunData = gunIndex.getGunData();
        BulletData bulletData = gunIndex.getBulletData();
        IGunOperator gunOperator = IGunOperator.fromLivingEntity(shooter);
        final float shotDamageMultiplier = this.shotDamageMultiplier;
        final float projectileSpeedMultiplier = this.projectileSpeedMultiplier;

        // 获取配件数据缓存
        AttachmentCacheProperty cacheProperty = gunOperator.getCacheProperty();
        if (cacheProperty == null) {
            GunMod.LOGGER.warn("shootOnce: cacheProperty is null for shooter={}, gunId={}. No bullet will be spawned.",
                    shooter.getId(), gunId);
            return;
        }

        //Handle Heat Data
        float heatInaccuracy = 1f;
        if (hasHeatData()) {
            GunHeatData heatData = Objects.requireNonNull(gunIndex.getGunData().getHeatData());
            float heatMax = modifyProperty(GunProperties.RuntimeOnly.MAX_HEAT, Float.class, heatData.getHeatMax());
            float heatPercentage = (getHeatAmount() / heatMax);
            heatInaccuracy *= Mth.lerp(heatPercentage, heatData.getMinInaccuracy(), heatData.getMaxInaccuracy());
        }

        // 散射影响
        InaccuracyType inaccuracyType = InaccuracyType.getInaccuracyType(shooter);
        final float unmodifiedInaccuracy = cacheProperty.getCache(GunProperties.INACCURACY).get(inaccuracyType) * heatInaccuracy;
        final float inaccuracy = Math.max(0, modifyProperty(GunProperties.INACCURACY, Float.class, unmodifiedInaccuracy));

        // 消音器影响
        // 使用消音这个选项对于射手来说是在客户端处理的，脚本改了没用，所以干脆不让改了
        Pair<Integer, Boolean> silence = cacheProperty.getCache(SilenceModifier.ID);
        final int soundDistance = modifyProperty(GunProperties.RuntimeOnly.SOUND_DISTANCE, Integer.class, silence.left());
        final boolean useSilenceSound = silence.right();

        // 子弹飞行速度
        float speed = modifyProperty(GunProperties.AMMO_SPEED, Float.class, cacheProperty.getCache(GunProperties.AMMO_SPEED));
        speed *= AmmoConfig.GLOBAL_BULLET_SPEED_MODIFIER.get();
        float processedSpeed = Mth.clamp((speed / 20) * projectileSpeedMultiplier, 0, Float.MAX_VALUE);
        // 弹丸数量
        int bulletAmount = modifyProperty(GunProperties.RuntimeOnly.BULLET_AMOUNT, Integer.class, Math.max(bulletData.getBulletAmount(), 1));

        // 连发数量
        FireMode fireMode = abstractGunItem.getFireMode(itemStack);
        int cycles = modifyProperty(GunProperties.RuntimeOnly.BURST_COUNT, Integer.class, fireMode == FireMode.BURST ? gunData.getBurstData().getCount() : 1);
        // 连发间隔
        long period = modifyProperty(GunProperties.RuntimeOnly.BURST_SHOOT_INTERVAL, Long.class, fireMode == FireMode.BURST ? gunData.getBurstShootInterval() : 1);

        scheduleCycle("shoot_cycle", () -> runShootCycle(consumeAmmo, gunData, bulletData, gunOperator,
                shotDamageMultiplier, inaccuracy, soundDistance, useSilenceSound, processedSpeed, bulletAmount),
                0, period, cycles);
    }

    /**
     * Stable hook for one execution of the server-side shoot cycle.
     */
    protected boolean runShootCycle(boolean consumeAmmo, GunData gunData, BulletData bulletData,
                                    IGunOperator gunOperator, float shotDamageMultiplier, float inaccuracy,
                                    int soundDistance, boolean useSilenceSound, float processedSpeed, int bulletAmount) {
        if (!canContinueShootCycle() || !isBoundDraw()) {
            return false;
        }
        // 触发击发事件
        GunFireEvent gunFireEvent = new GunFireEvent(shooter, itemStack, LogicalSide.SERVER);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(gunFireEvent);
        // A pre listener may switch stacks or redraw synchronously.
        if (!isBoundDraw()) {
            return false;
        }
        boolean fire = !gunFireEvent.isCanceled();
        if (fire) {
            // Ammo sources and Lua heat hooks can redraw synchronously. A committed debit
            // cannot always be refunded, but a stale action must never spawn or announce.
            if (consumeAmmo && !this.reduceAmmoOnce()) return false;
            if (!isBoundDraw()) return false;
            //Handle Heat Data
            if (gunIndex.getGunData().hasHeatData()) {
                handleShootHeatWithScript();
            }
            if (!isBoundDraw()) return false;
            // 获取射击方向（pitch 和 yaw）
            float pitch = pitchSupplier != null ? pitchSupplier.get() : shooter.getXRot();
            float yaw = yawSupplier != null ? yawSupplier.get() : shooter.getYRot();
            if (!isBoundDraw()) return false;
            if (gunOperator.getCacheProperty() != null) {
                applyRecoilPush(gunOperator.getCacheProperty(), bulletAmount, pitch, yaw);
            }
            if (!isBoundDraw()) return false;
            // 生成子弹；only notify observers after the spawn hook returns successfully.
            spawnProjectiles(gunData, bulletData, gunOperator, shotDamageMultiplier, inaccuracy,
                    processedSpeed, bulletAmount, pitch, yaw);
            // A projectile hook/world event can redraw synchronously. A spawned pellet
            // cannot be recalled, but no later notification belongs to the new draw.
            if (!isBoundDraw()) return false;
            NetworkHandler.sendToTrackingEntity(new ServerMessageGunFire(shooter.getId(), itemStack), shooter);
            // 播放枪声
            if (soundDistance > 0) {
                String soundId = useSilenceSound ? SoundManager.SILENCE_3P_SOUND : SoundManager.SHOOT_3P_SOUND;
                SoundManager.sendSoundToNearby(shooter, soundDistance, gunId, gunDisplayId, soundId, 0.8f, 0.9f + shooter.getRandom().nextFloat() * 0.125f);
            }
            // 1.2.0：弹丸与枪声之后发布击发后事件，并通知观察者（不含射手本人）。
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new GunFirePostEvent(shooter, itemStack, LogicalSide.SERVER));
            ServerMessageGunActionPost.notifyClients(ServerMessageGunActionPost.Kind.FIRE, shooter, itemStack);
        }
        return true;
    }

    /**
     * 后坐推力：把与射击方向相反的冲量加到射手自身的速度上（配件可改），并同步给本人客户端。
     * 乘坐载具的玩家不推；趴下视为着地。数值钳制在 GunRecoilPushData 内完成。
     */
    private void applyRecoilPush(AttachmentCacheProperty cacheProperty, int bulletAmount, float pitch, float yaw) {
        GunRecoilPushData recoilPush = cacheProperty.getCache(RecoilPushModifier.ID);
        if (recoilPush == null) {
            return;
        }
        if (!(shooter instanceof Player player) || player.isPassenger()) {
            return;
        }
        boolean crawling = !player.isSwimming() && player.getPose() == Pose.SWIMMING;
        boolean onGround = player.onGround() || crawling;
        boolean sneaking = player.getPose() == Pose.CROUCHING;
        double strength = recoilPush.getFinalStrength(onGround, sneaking, crawling, bulletAmount);
        if (strength <= 0.0D) {
            return;
        }
        Vec3 push = Vec3.directionFromRotation(pitch, yaw).scale(-strength);
        player.setDeltaMovement(player.getDeltaMovement().add(push));
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.connection.send(new ClientboundSetEntityMotionPacket(serverPlayer));
        }
    }

    /**
     * Stable continuation check for a scheduled server-side shoot cycle.
     */
    protected boolean canContinueShootCycle() {
        // 如果射击者死亡，取消射击
        if (shooter.isDeadOrDying()) {
            return false;
        }
        // 如果武器变了，取消射击
        return shooter.getMainHandItem().equals(itemStack) && !shooter.getMainHandItem().isEmpty();
    }

    /**
     * Stable server-side projectile creation hook for one shot.
     */
    protected void spawnProjectiles(GunData gunData, BulletData bulletData, IGunOperator gunOperator,
                                    float shotDamageMultiplier, float inaccuracy, float processedSpeed,
                                    int bulletAmount, float pitch, float yaw) {
        Level world = shooter.level();
        Identifier ammoId = gunData.getAmmoId();
        for (int i = 0; i < bulletAmount; i++) {
            // addFreshEntity and gun hooks can synchronously invoke third-party code.
            // Never continue building pellets against a replacement draw.
            if (!isBoundDraw()) return;
            boolean isTracer = bulletData.hasTracerAmmo() && gunOperator.nextBulletIsTracer(bulletData.getTracerCountInterval());
            if (!isBoundDraw()) return;
            EntityKineticBullet bullet = new EntityKineticBullet(world, shooter, itemStack, ammoId, gunId,
                    gunDisplayId, isTracer, gunData, bulletData);
            if (!isBoundDraw()) return;
            bullet.applyShotgunDamageSpread(bulletAmount);
            bullet.setShotDamageMultiplier(shotDamageMultiplier);
            abstractGunItem.doBulletSpread(dataHolder, itemStack, shooter, bullet, i, processedSpeed,
                    inaccuracy, pitch, yaw);
            if (!isBoundDraw()) return;
            world.addFreshEntity(bullet);
        }
    }

    /**
     * Stable hook for dispatching shoot-heat handling to Lua or the built-in fallback.
     */
    protected void handleShootHeatWithScript() {
        resolveScriptFunction(gunIndex, "handle_shoot_heat")
                .ifPresentOrElse(
                        func -> func.call(CoerceJavaToLua.coerce(this)),
                        this::handleShootHeat
                );
    }

    private <T> T modifyProperty(GunProperty<?> property, Class<T> type, T value) {
        return abstractGunItem.modifyProperty(dataHolder, itemStack, shooter, property, type, value);
    }

    private <T> T modifyProperty(String id, Class<T> type, T value) {
        return abstractGunItem.modifyProperty(dataHolder, itemStack, shooter, id, type, value);
    }

    /**
     * 处理一次射击的过热变化
     */
    public void handleShootHeat() {
        GunHeatData heatData = gunIndex.getGunData().getHeatData();
        if (heatData == null) {
            return;
        }
        float newHeat = Math.min(abstractGunItem.getHeatAmount(itemStack) + heatData.getHeatPerShot(), heatData.getHeatMax());
        abstractGunItem.setHeatAmount(itemStack, newHeat);
        if (newHeat >= heatData.getHeatMax()) {
            abstractGunItem.setOverheatLocked(itemStack, true);
        }
    }

    /**
     * 让枪械内的子弹减少一发。会遵从栓动、闭膛待击和开膛待机的规律，消耗枪管内子弹或者弹匣内子弹。
     * 如果没有可以消耗的子弹，这个方法会返回 false。例如栓动步枪，虽然弹匣内有子弹，但是在 bolt 之前枪管内没有子弹，那么就会返回 false，
     *
     * @return 是否成功减少子弹。
     */
    public boolean reduceAmmoOnce() {
        Bolt boltType = TimelessAPI.getCommonGunIndex(abstractGunItem.getGunId(itemStack))
                .map(index -> index.getGunData().getBolt())
                .orElse(null);
        // 膛内是否有子弹
        boolean hasAmmoInBarrel = abstractGunItem.hasBulletInBarrel(itemStack) && boltType != Bolt.OPEN_BOLT;
        // 背包内是否还有子弹 (创造模式是否消耗背包备弹)
        boolean hasInventoryAmmo = abstractGunItem.hasInventoryAmmo(shooter, itemStack, isReloadingNeedConsumeAmmo());
        // Availability may be supplied by another mod and can synchronously redraw.
        if (!isBoundDraw()) return false;
        // 判断没有子弹的条件 (背包直读且包内没子弹 / 非背包直读且弹匣子弹数 < 1)
        boolean noAmmo = useInventoryAmmo() && !hasInventoryAmmo ||
                !useInventoryAmmo() && abstractGunItem.getCurrentAmmoCount(itemStack) < 1;
        if (boltType == null) {
            return false;
        }
        // 栓动逻辑
        if (boltType == Bolt.MANUAL_ACTION) {
            // 没有膛内子弹无法射击
            if (!hasAmmoInBarrel) {
                return false;
            }
            // 没有弹匣内的子弹则消耗枪膛内的子弹
            abstractGunItem.setBulletInBarrel(itemStack, false);
            return true;
        }
        // 闭膛逻辑
        if (boltType == Bolt.CLOSED_BOLT) {
            // 如果有弹匣内的子弹则优先消耗弹匣内的子弹
            if (!noAmmo) {
                // 如果背包直读则背包内射击后弹药 - 1
                if (useInventoryAmmo()) {
                    return consumeAmmoFromPlayer(1) == 1;
                }
                // 如果非背包直读则弹匣内子弹 - 1
                abstractGunItem.reduceCurrentAmmoCount(itemStack);
                return true;
            }
            // 没有膛内子弹无法射击
            if (!hasAmmoInBarrel) {
                return false;
            }
            // 没有弹匣内的子弹则消耗枪膛内的子弹
            abstractGunItem.setBulletInBarrel(itemStack, false);
            return true;
        }
        // 开膛逻辑
        if (boltType == Bolt.OPEN_BOLT) {
            // 没有子弹无法射击
            if (noAmmo) {
                return false;
            }
            // 如果背包直读则背包内射击后弹药 - 1
            if (useInventoryAmmo()) {
                return consumeAmmoFromPlayer(1) == 1;
            }
            // 如果非背包直读则弹匣内子弹 - 1
            abstractGunItem.reduceCurrentAmmoCount(itemStack);
            return true;
        }
        // 非三种已知 Bolt 类型 (目前不会出现)，默认返回 false
        return false;
    }

    /**
     * 获取从开始换弹到现在经历的时间，单位为 ms
     *
     * @return 开始换弹到现在经历的时间，单位为 ms
     */
    public long getReloadTime() {
        if (dataHolder.reloadTimestamp == -1) {
            return 0;
        }
        return System.currentTimeMillis() - dataHolder.reloadTimestamp;
    }

    /**
     * 获取从开始拉栓到现在经历的时间，单位为 ms
     *
     * @return 开始拉栓到现在经历的时间，单位为 ms
     */
    public long getBoltTime() {
        if (!dataHolder.isBolting) {
            return 0;
        }
        return System.currentTimeMillis() - dataHolder.boltTimestamp;
    }

    /**
     * 获取枪械的射击间隔，单位毫秒）
     *
     * @return 射击间隔
     */
    public long getShootInterval() {
        FireMode fireMode = abstractGunItem.getFireMode(itemStack);
        if (fireMode == FireMode.BURST) {
            long coolDown = (long) (gunIndex.getGunData().getBurstData().getMinInterval() * 1000f);
            // 给 5 ms 的窗口时间，以平衡延迟
            coolDown = coolDown - 5;
            return Math.max(coolDown, 0L);
        }
        long coolDown = gunIndex.getGunData().getShootInterval(this.shooter, fireMode, itemStack);
        // 给 5 ms 的窗口时间，以平衡延迟
        coolDown = coolDown - 5;
        return Math.max(coolDown, 0L);
    }

    /**
     * 返回上次射击的 timestamp(系统时间)，单位为毫秒。此值在切枪时会重置为 -1。
     *
     * @return 上次射击的 timestamp，在切枪时会重置为 -1。
     */
    public long getLastShootTimestamp() {
        return dataHolder.getLastShootTimestampMillis();
    }

    /**
     * 调整射击间隔。
     * 射击间隔比较特殊，它在客户端和服务端上是分别计算的。因此你还需要在状态机脚本中重复进行一次这个操作。
     *
     * @param alpha 需要加上或减少的射击间隔，单位为毫秒。正数即增加射击间隔，负数则是减少。
     * @see GunAnimationStateContext#adjustClientShootInterval
     */
    public void adjustShootInterval(long alpha) {
        dataHolder.shootTimestamp += alpha;
    }

    /**
     * 调整换弹时间
     *
     * @param alpha 需要加上或减少的换弹时间，单位为毫秒。正数即增加换弹时间（加快换弹进度），负数则是减少（减慢换弹进度）。
     */
    public void adjustReloadTime(long alpha) {
        dataHolder.reloadTimestamp -= alpha;
    }

    /**
     * 调整拉栓时间
     *
     * @param alpha 需要加上或减少的拉栓时间，单位为毫秒。正数即增加拉栓时间（加快拉栓进度），负数则是减少（减慢拉栓进度）。
     */
    public void adjustBoltTime(long alpha) {
        dataHolder.boltTimestamp -= alpha;
    }

    /**
     * 获取瞄准进度。
     *
     * @return 范围 0~1。0 代表未瞄准，1 代表瞄准完成。
     */
    public float getAimingProgress() {
        return dataHolder.aimingProgress;
    }

    // 蓄力相关方法
    /**
     * 本次射击的蓄力进度。此上下文仅在射击流程期间可用，非射击期间调用时返回的值没有意义
     * @return 蓄力进度
     */
    public float getChargeProgress() {
        return dataHolder.chargeProgress;
    }

    /**
     * 当前开火模式下，枪械是否有蓄力配置
     * @return 蓄力进度
     */
    public boolean hasChargeData() {
        return getChargeData() != null;
    }

    /**
     * 当前开火模式下，蓄力的最大进度
     */
    public float getMaxCharge() {
        ChargeData chargeData = getChargeData();
        return chargeData == null ? 0f : chargeData.getMaxCharge();
    }

    /**
     * 当前开火模式下，蓄力的开火阈值
     */
    public float getFireThreshold() {
        ChargeData chargeData = getChargeData();
        return chargeData == null ? 0f : chargeData.getFireThreshold();
    }

    /**
     * 计算本次射击的蓄力进度。此上下文仅在射击流程期间可用，非射击期间调用时返回的值没有意义
     */
    public float getChargeRatio() {
        float maxCharge = getMaxCharge();
        if (maxCharge <= 0f) {
            return 0f;
        }
        return Math.max(0f, Math.min(getChargeProgress() / maxCharge, 1f));
    }

    /**
     * 设置本次射击的额外伤害倍率（0-256）。此方法仅在射击流程期间可用，非射击调用时没有任何意义
     */
    public void setShotDamageMultiplier(float multiplier) {
        this.shotDamageMultiplier = clampMultiplier(multiplier);
    }

    /**
     * 获取本次射击的额外伤害倍率。此方法仅在射击流程期间可用，非射击调用时没有任何意义
     */
    public float getShotDamageMultiplier() {
        return shotDamageMultiplier;
    }

    /**
     * 设置本次射击的额外弹速倍率（0-256）。此方法仅在射击流程期间可用，非射击调用时没有任何意义
     */
    public void setProjectileSpeedMultiplier(float multiplier) {
        this.projectileSpeedMultiplier = clampMultiplier(multiplier);
    }

    /**
     * 获取本次射击的额外弹速倍率。此方法仅在射击流程期间可用，非射击调用时没有任何意义
     */
    public float getProjectileSpeedMultiplier() {
        return projectileSpeedMultiplier;
    }

    private float clampMultiplier(float multiplier) {
        return Mth.clamp(multiplier, 0f, 256f);
    }

    /**
     * 获取玩家当前的换弹状态。
     *
     * @return 玩家当前的换弹状态 (序数)
     */
    public int getReloadStateType() {
        return dataHolder.reloadStateType.ordinal();
    }

    /**
     * 获取枪械当前的开火模式（全自动、半自动、连发等）。
     *
     * @return 开火模式 (序数)
     */
    public int getFireMode() {
        return abstractGunItem.getFireMode(itemStack).ordinal();
    }

    /**
     * 获取当前玩家射击是否需要消耗弹药。经过设置，创造模式的玩家可以不消耗弹药射击。
     *
     * @return 射击是否需要消耗弹药
     */
    public boolean isShootingNeedConsumeAmmo() {
        return IGunOperator.fromLivingEntity(shooter).consumesAmmoOrNot();
    }

    /**
     * 获取当前玩家换弹是否需要消耗弹药。一般来说创造模式下不需要消耗弹药。
     *
     * @return 换弹是否需要消耗弹药
     */
    public boolean isReloadingNeedConsumeAmmo() {
        return IGunOperator.fromLivingEntity(shooter).needCheckAmmo();
    }

    /**
     * 获取当前枪械需要的弹药数量。
     *
     * @return 当前枪械需要的弹药数量
     */
    public int getNeededAmmoAmount() {
        int maxAmmoCount = AttachmentDataUtils.getAmmoCountWithAttachment(itemStack, gunIndex.getGunData());
        int currentAmmoCount = abstractGunItem.getCurrentAmmoCount(itemStack);
        // 饱和差值：超载（拒退留存）或损坏的负数都钳到 [0, ...]，不溢出、不返回负需求。
        return MagazineCapacity.available(maxAmmoCount, currentAmmoCount);
    }

    /**
     * 获取弹匣中的备弹数。
     *
     * @return 返回弹匣中的备弹数，不计算已在枪管中的弹药。
     */
    public int getAmmoAmount() {
        return abstractGunItem.getCurrentAmmoCount(itemStack);
    }

    /**
     * 获取枪械弹匣的最大备弹数。
     *
     * @return 返回枪械弹匣的最大备弹数，不计算已在枪管中的弹药。
     */
    public int getMaxAmmoCount() {
        return AttachmentDataUtils.getAmmoCountWithAttachment(itemStack, gunIndex.getGunData());
    }

    /**
     * 获取枪械扩容等级。
     *
     * @return 扩容等级，范围 0 ~ 3。0 表示没有安装扩容弹匣，1 ~ 3 表示安装了扩容等级 1 ~ 3 的扩容弹匣
     */
    public int getMagExtentLevel() {
        return AttachmentDataUtils.getMagExtendLevel(itemStack, gunIndex.getGunData());
    }

    /**
     * 尽可能多地从玩家身上 (或者虚拟备弹) 消耗掉弹药，返回消耗的数量
     *
     * @param neededAmount 需要的弹药数量
     * @return 实际消耗的弹药数量
     */
    public int consumeAmmoFromPlayer(int neededAmount) {
        if (neededAmount <= 0) {
            return 0;
        }
        // 如果处于背包直读并且创造模式不消耗的情况
        if (useInventoryAmmo() && !isReloadingNeedConsumeAmmo()) {
            return neededAmount;
        }
        if (abstractGunItem.useDummyAmmo(itemStack)) {
            return abstractGunItem.findAndExtractDummyAmmo(itemStack, neededAmount);
        }
        return AmmoSourceRegistry.consumeAmmo(shooter, itemStack, neededAmount);
    }

    /**
     * Reload-only transfer. Returns the number retained on the gun (unlike putAmmoInMagazine,
     * which returns overflow). Check current capacity before debiting the reserve. A custom
     * source can reenter and shrink capacity during its callback, so retain paid overflow on
     * the gun rather than silently discard it, even if it temporarily exceeds capacity.
     * If the API is rebound during the debit, stop the script loop (return zero) and attempt
     * to retain the paid rounds on the original stack rather than credit a different gun.
     */
    public int loadMagazineFromReserve(int requested) {
        if (requested <= 0 || useInventoryAmmo()) return 0;
        return transferMagazineFromReserve(requested, reloadDebitsReserve());
    }

    /** The sister respawn hook consumes in survival even for infinite-reload guns. Preserve
     * that policy while using the same paid-overflow handling as the normal reload path. */
    public int loadMagazineForRespawn(int requested) {
        if (!(shooter instanceof ServerPlayer player)) return 0;
        return transferMagazineFromReserve(requested, !player.isCreative());
    }

    private int transferMagazineFromReserve(int requested, boolean debited) {
        if (requested <= 0 || useInventoryAmmo()) return 0;
        int wanted = Math.min(requested, getNeededAmmoAmount());
        if (wanted <= 0) return 0;
        var target = itemStack;
        var gun = abstractGunItem;
        var index = gunIndex;
        var owner = shooter;
        int funded = debited ? consumeAmmoFromPlayer(wanted) : wanted;
        if (funded <= 0) return 0;
        if (itemStack != target || abstractGunItem != gun || gunIndex != index || shooter != owner
                || target.isEmpty() || target.getItem() != gun) {
            if (debited) retainPaidRounds(gun, target, funded);
            return 0;
        }
        int overflow = putAmmoInMagazine(funded);
        return funded - overflow + (debited ? retainPaidRounds(gun, target, overflow) : 0);
    }

    /** Complete a magazine reload for the bundled xmag script without continuing on a
     * different gun or shooter if a custom source rebinds this API during its callback.
     * With no reserve, an existing magazine round may still be fed as before. */
    public void finishMagazineReloadFromReserve(boolean chamberIfEmpty) {
        var target = itemStack;
        var gun = abstractGunItem;
        var index = gunIndex;
        var owner = shooter;
        loadMagazineFromReserve(getNeededAmmoAmount());
        if (itemStack != target || abstractGunItem != gun || gunIndex != index || shooter != owner
                || target.isEmpty() || target.getItem() != gun) return;
        if (chamberIfEmpty && !hasAmmoInBarrel() && index.getGunData().getBolt() != Bolt.OPEN_BOLT
                && removeAmmoFromMagazine(1) != 0) {
            setAmmoInBarrel(true);
        }
    }

    /** A script's empty feed must not set the chamber when a partial/custom source supplies zero. */
    public boolean loadChamberFromReserve() {
        if (useInventoryAmmo() || gunIndex.getGunData().getBolt() == Bolt.OPEN_BOLT || hasAmmoInBarrel()) return false;
        var target = itemStack;
        var gun = abstractGunItem;
        var index = gunIndex;
        var owner = shooter;
        boolean debited = reloadDebitsReserve();
        if (debited && consumeAmmoFromPlayer(1) != 1) return false;
        if (itemStack != target || abstractGunItem != gun || gunIndex != index || shooter != owner
                || target.isEmpty() || target.getItem() != gun) {
            if (debited) retainPaidRounds(gun, target, 1);
            return false;
        }
        // A reentrant provider may have chambered a round while consuming. Do not overwrite
        // it; keep the paid round in the magazine instead, even if that is temporarily full.
        if (hasAmmoInBarrel()) {
            if (debited) retainPaidRounds(gun, target, 1);
            return false;
        }
        setAmmoInBarrel(true);
        return true;
    }

    private int retainPaidRounds(AbstractGunItem gun, ItemStack target, int rounds) {
        if (rounds <= 0 || target.isEmpty() || target.getItem() != gun) return 0;
        int current = Math.max(0, gun.getCurrentAmmoCount(target));
        int retained = (int) Math.min((long) rounds, (long) Integer.MAX_VALUE - current);
        if (retained > 0) gun.setCurrentAmmoCount(target, current + retained);
        // No int-backed magazine can retain more than Integer.MAX_VALUE. An arbitrary
        // third-party provider can also change/remove the stack or refuse refunds; its
        // callbacks are not transactional, so those pathological cases remain unproven.
        return retained;
    }

    private boolean reloadDebitsReserve() {
        return isReloadingNeedConsumeAmmo() && !gunIndex.getGunData().getReloadData().isInfinite();
    }

    /**
     * 检查玩家身上（或者虚拟备弹）是否有弹药可以消耗，通常用于循环换弹的打断。
     * 创造模式及无限换弹不需要备弹。
     *
     * @return 玩家身上（或者虚拟备弹）是否有弹药可以消耗
     */
    public boolean hasAmmoToConsume() {
        if (!reloadDebitsReserve()) {
            return true;
        }
        if (abstractGunItem.useDummyAmmo(itemStack)) {
            return abstractGunItem.getDummyAmmoAmount(itemStack) > 0;
        }
        return AmmoSourceRegistry.hasAmmo(shooter, itemStack);
    }

    /**
     * 将子弹推入弹匣。
     *
     * @param amount 需要推入的子弹数量
     * @return 多余的子弹
     */
    public int putAmmoInMagazine(int amount) {
        if (amount <= 0) return 0;
        int maxAmmoCount = AttachmentDataUtils.getAmmoCountWithAttachment(itemStack, gunIndex.getGunData());
        int currentAmmoCount = Math.max(0, abstractGunItem.getCurrentAmmoCount(itemStack));
        int inserted = MagazineCapacity.accepted(maxAmmoCount, currentAmmoCount, amount);
        // A failed detach refund may leave more rounds than the new capacity. Loading must
        // not clamp those rounds away, even when a reload completes with zero free space.
        if (inserted > 0) abstractGunItem.setCurrentAmmoCount(itemStack, currentAmmoCount + inserted);
        return amount - inserted;
    }

    /**
     * 将子弹从弹匣移除。
     *
     * @param amount 需要移除的数量
     * @return 成功移除的数量
     */
    public int removeAmmoFromMagazine(int amount) {
        if (amount <= 0) {
            return 0;
        }
        int currentAmmoCount = abstractGunItem.getCurrentAmmoCount(itemStack);
        // 保留本线守卫，不随姊妹线改形状：损坏的负库存必须返回 0 且不变更。
        // 姊妹线形状会清零并返回负数，而默认包多支栓动脚本以「返回值 ~= 0」判上膛，
        // 那样一枚损坏的负库存会被凭空上膛（离线守恒测试在 CI 中证实了这一点）。
        if (currentAmmoCount <= 0) {
            return 0;
        }
        int removed = Math.min(currentAmmoCount, amount);
        abstractGunItem.setCurrentAmmoCount(itemStack, currentAmmoCount - removed);
        return removed;
    }

    /**
     * 获取弹匣内子弹数量。
     *
     * @return 弹匣内子弹数量
     */
    public int getAmmoCountInMagazine() {
        return abstractGunItem.getCurrentAmmoCount(itemStack);
    }

    /** Lua settlement: barrel is 0/1, amount is nonnegative or -1 for the whole magazine. */
    public int unloadAmmo(int barrel, int amount) {
        if ((barrel != 0 && barrel != 1) || amount < -1) {
            return 0;
        }
        return abstractGunItem.unloadAmmo(itemStack, shooter, barrel == 1, amount);
    }

    /**
     * 获取枪膛内是否有子弹。
     *
     * @return 枪膛内是否有子弹.如果是开膛待击的枪械，则此方法返回 false。
     */
    public boolean hasAmmoInBarrel() {
        Bolt boltType = gunIndex.getGunData().getBolt();
        return boltType != Bolt.OPEN_BOLT && abstractGunItem.hasBulletInBarrel(itemStack);
    }

    /**
     * 设置枪膛内是否有子弹
     */
    public void setAmmoInBarrel(boolean ammoInBarrel) {
        abstractGunItem.setBulletInBarrel(itemStack, ammoInBarrel);
    }

    /**
     * 将任意 lua 对象数据缓存到玩家数据中。用于脚本中异步传递数据，或者跨方法传递数据。
     *
     * @param luaValue 缓存的 lua 对象
     */
    public void cacheScriptData(LuaValue luaValue) {
        this.dataHolder.scriptData = luaValue;
    }

    /**
     * 将玩家数据中缓存的 lua 对象取出。
     *
     * @return 缓存的 lua 对象
     */
    public LuaValue getCachedScriptData() {
        return dataHolder.scriptData;
    }

    /**
     * 获取在枪械 data 中声明的脚本参数
     *
     * @return 脚本参数表
     */
    public LuaTable getScriptParams() {
        LuaTable param = gunIndex.getScriptParam();
        return param == null ? new LuaTable() : param;
    }

    /**
     * 委托延迟的循环任务，在主线程执行，是线程安全的，但是时间不是严格的，粒度取决于 TPS。
     *
     * @param value    应当是一个返回 boolean 的 LuaFunction。如果返回 false ，则将退出循环。
     * @param delayMs  延迟执行的时间。
     * @param periodMs 循环执行的间隔。
     * @param cycles   最大循环次数。-1 代表无限次。
     */
    public void safeAsyncTask(LuaValue value, long delayMs, long periodMs, int cycles) {
        LuaFunction func = value.checkfunction();
        scheduleCycle("safe_async_task", () -> runLuaCycleTask(func), delayMs, periodMs, cycles);
    }

    private void scheduleCycle(String operation, BooleanSupplier action, long delayMs, long periodMs, int cycles) {
        // An old callback must not cancel the reload/script state of a replacement stack.
        CycleTaskHelper.addCycleTask(() -> isBoundDraw() && GunScriptGuard.run(dataHolder, shooter, gunId,
                operation, action::getAsBoolean, false), delayMs, periodMs, cycles);
    }

    private boolean isBoundDraw() {
        return dataHolder != null && boundDraw == dataHolder.drawGeneration() && !dataHolder.gunScriptFailed
                && dataHolder.isDrawnGunItem(itemStack) && !shooter.isRemoved() && !shooter.isDeadOrDying() && shooter.getMainHandItem() == itemStack
                && !itemStack.isEmpty() && gunId != null && gunId.equals(dataHolder.currentGunId)
                && abstractGunItem != null && gunId.equals(abstractGunItem.getGunId(itemStack));
    }

    /**
     * Executes one Lua cycle callback and returns whether the scheduled cycle should continue.
     */
    protected boolean runLuaCycleTask(LuaFunction func) {
        return func.call().checkboolean();
    }

    /**
     * 获取当前系统时间，单位毫秒。
     *
     * @return 当前系统时间
     */
    public long getCurrentTimestamp() {
        return System.currentTimeMillis();
    }

    /**
     * 真实系统时间（Unix 毫秒），用于需要日期的脚本，不用于动作冷却。
     * 26.3 把它作为 {@code getCurrentTimestamp} 改指统一逻辑时钟时的旧墙钟别名；
     * 本线统一逻辑时钟尚未移植（见台账 OPEN 项），故两法当前同值，枪包脚本显式调用
     * 本方法时在两条线上行为一致。
     *
     * @return 当前 Unix 时间（毫秒）
     */
    public long getRealSystemTimestamp() {
        return System.currentTimeMillis();
    }

    /**
     * 获取枪械的配件 ID
     *
     * @return 配件 ID, 如果类型错误或者对应的配件不存在则返回空配件 ID 'tacz:empty'
     */
    public String getAttachment(String type) {
        try {
            AttachmentType t = AttachmentType.valueOf(type);
            return abstractGunItem.getAttachmentId(itemStack, t).toString();
        } catch (IllegalArgumentException e) {
            return DefaultAssets.EMPTY_ATTACHMENT_ID.toString();
        }
    }

    /**
     * 返回一个当前枪械物品的 NBT 访问器。除非要保存持久化数据，你不应该频繁调用这个方法。<br/>
     * 参见 {@link LuaNbtAccessor}
     *
     * @return NBT 访问器
     */
    public LuaNbtAccessor getNbt() {
        return nbtUtil;
    }

    /**
     * 返回一个关于当前开枪实体的工具。这个访问器提供了一些常用的方法，例如发送系统消息、发送ActionBar、创建文本组件等。<br/>
     * 参见 {@link LuaEntityAccessor}
     *
     * @return 实体访问器
     */
    public LuaEntityAccessor getEntityUtil() {
        if (entityAccessor == null) {
            entityAccessor = new LuaEntityAccessor(shooter);
        }
        return entityAccessor;
    }

    public void setShooter(LivingEntity shooter) {
        this.shooter = shooter;
    }

    public void setItemStack(ItemStack itemStack) {
        this.itemStack = itemStack;
        initGunItem();
    }

    public void setPitchSupplier(Supplier<Float> pitchSupplier) {
        this.pitchSupplier = pitchSupplier;
    }

    public void setYawSupplier(Supplier<Float> yawSupplier) {
        this.yawSupplier = yawSupplier;
    }

    public LivingEntity getShooter() {
        return shooter;
    }

    public ItemStack getItemStack() {
        return itemStack;
    }

    public AbstractGunItem getAbstractGunItem() {
        return abstractGunItem;
    }

    public CommonGunIndex getGunIndex() {
        return gunIndex;
    }

    public void setHeatAmount(float amount) {
        abstractGunItem.setHeatAmount(itemStack, amount);
    }

    public float getHeatAmount() {
        return abstractGunItem.getHeatAmount(itemStack);
    }

    public boolean hasHeatData() {
        return gunIndex.getGunData().getHeatData() != null;
    }

    public float getHeatMinRpm() {
        if (hasHeatData()) return gunIndex.getGunData().getHeatData().getMinRpmMod();
        return 0f;
    }

    public float getHeatMaxRpm() {
        if (hasHeatData()) return gunIndex.getGunData().getHeatData().getMaxRpmMod();
        return 0f;
    }

    public float getHeatMinInaccuracy() {
        if (hasHeatData()) return gunIndex.getGunData().getHeatData().getMinInaccuracy();
        return 0f;
    }

    public float getHeatMaxInaccuracy() {
        if (hasHeatData()) return gunIndex.getGunData().getHeatData().getMaxInaccuracy();
        return 0f;
    }

    public float getHeatMax() {
        if (hasHeatData()) return gunIndex.getGunData().getHeatData().getHeatMax();
        return 0f;
    }

    public float getHeatPerShot() {
        if (hasHeatData()) return gunIndex.getGunData().getHeatData().getHeatPerShot();
        return 0f;
    }

    public boolean isOverheatLocked() {
        return abstractGunItem.isOverheatLocked(itemStack);
    }

    public void setOverheatLocked(boolean locked) {
        abstractGunItem.setOverheatLocked(itemStack, locked);
    }

    public long getOverheatTime() {
        if (hasHeatData()) return gunIndex.getGunData().getHeatData().getOverHeatTime();
        return 0;
    }

    public long getCoolingDelay() {
        if (hasHeatData()) return gunIndex.getGunData().getHeatData().getCoolingDelay();
        return 0;
    }

    public float calcHeatReduction(long heatTimestamp) {
        GunHeatData heatData = gunIndex.getGunData().getHeatData();
        if (heatData != null) {
            return ((float) (System.currentTimeMillis() - heatTimestamp) / 10000f)
                    * heatData.getCoolingMultiplier();
        }
        return 0f;
    }

    // Keep the numeric form as part of the gun-pack Lua ABI. LuaJ can wrap Java enums, but external
    // packs already use stable primitive values and removing this bridge would be a compatibility break.
    public int getBoltByInt() {
        Bolt bolt = gunIndex.getGunData().getBolt();
        if (bolt == Bolt.MANUAL_ACTION) {
            return 1;
        }
        if (bolt == Bolt.CLOSED_BOLT) {
            return 2;
        }
        if (bolt == Bolt.OPEN_BOLT) {
            return 3;
        }
        return 0;
    }

    public Bolt getBolt() {
        return gunIndex.getGunData().getBolt();
    }

    private ChargeData getChargeData() {
        FireMode fireMode = abstractGunItem.getFireMode(itemStack);
        return gunIndex.getGunData().getChargeData(fireMode);
    }

    public void setDataHolder(ShooterDataHolder dataHolder) {
        this.dataHolder = dataHolder;
        this.boundDraw = dataHolder == null ? -1 : dataHolder.drawGeneration();
    }

    public boolean useInventoryAmmo() {
        return abstractGunItem.useInventoryAmmo(itemStack);
    }

    ShooterDataHolder getDataHolder() {
        return this.dataHolder;
    }

    private void initGunItem() {
        if (itemStack == null || !(itemStack.getItem() instanceof AbstractGunItem gunItem)) {
            gunIndex = null;
            abstractGunItem = null;
            return;
        }
        gunId = gunItem.getGunId(itemStack);
        gunDisplayId = gunItem.getGunDisplayId(itemStack);
        Optional<CommonGunIndex> gunIndexOptional = TimelessAPI.getCommonGunIndex(gunId);
        gunIndex = gunIndexOptional.orElse(null);
        abstractGunItem = gunItem;
        CustomData customData = itemStack.get(DataComponents.CUSTOM_DATA);
        if (customData != null && !customData.isEmpty()) {
            nbtUtil = new LuaNbtAccessor(customData.copyTag());
        }
    }


    /**
     * Resolves a named Lua function without changing the caller-specific invocation or fallback.
     *
     * @param gunIndex gun index whose script is queried; callers already reject {@code null}
     * @param methodName Lua method name
     * @return the function, or an empty optional when the script or method is absent
     */
    protected Optional<LuaFunction> resolveScriptFunction(CommonGunIndex gunIndex, String methodName) {
        return Optional.ofNullable(gunIndex.getScript())
                .map(script -> checkFunction(script.get(methodName)));
    }

    private LuaFunction checkFunction(LuaValue luaValue) {
        if (luaValue.isfunction()) {
            return (LuaFunction) luaValue;
        } else if (luaValue.isnil()) {
            return null;
        } else {
            throw new LuaError("bad argument: function or nil expected, got " + luaValue.typename());
        }
    }
}