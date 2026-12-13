package com.tacz.guns.event;

import com.tacz.guns.GunMod;
import com.tacz.guns.api.LogicalSide;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.event.common.GunFirePostEvent;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.config.common.GunConfig;
import com.tacz.guns.resource.modifier.custom.SilenceModifier;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import com.tacz.guns.util.AttachmentDataUtils;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/**
 * 枪声激怒生物。1.2.0 在姊妹线由 TaCZFabric 挂到 Fabric 的 GunFirePostEvent.EVENT 上；
 * 本线 GunFirePostEvent 走 NeoForge 游戏总线，故直接作为静态订阅者。
 */
@EventBusSubscriber(modid = GunMod.MOD_ID)
public class GunSoundAngerEvent {
    @SubscribeEvent
    public static void onGunFire(GunFirePostEvent event) {
        if (event.getLogicalSide() != LogicalSide.SERVER || !(event.getShooter() instanceof ServerPlayer player)) {
            return;
        }
        if (!GunConfig.ENABLE_GUN_SOUND_ANGER.get() || player instanceof FakePlayer || player.isCreative() || player.isSpectator()) {
            return;
        }

        ItemStack gunItem = event.getGunItemStack();
        IGun gun = IGun.getIGunOrNull(gunItem);
        if (gun == null) {
            return;
        }

        TimelessAPI.getCommonGunIndex(gun.getGunId(gunItem)).ifPresent(gunIndex -> {
            GunData gunData = gunIndex.getGunData();
            if (hasSilencer(gunItem, gunData)) {
                return;
            }

            float fireMultiplier = gunData.getFireSound().getFireMultiplier();
            int neutralRadius = getCappedRadius(GunConfig.DEFAULT_GUN_SOUND_NEUTRAL_MOB_ANGER_DISTANCE.get(), fireMultiplier);
            int hostileRadius = getCappedRadius(GunConfig.DEFAULT_GUN_SOUND_HOSTILE_MOB_ANGER_DISTANCE.get(), fireMultiplier);
            if (neutralRadius <= 0 && hostileRadius <= 0) {
                return;
            }

            angerMobs(player, neutralRadius, hostileRadius);
        });
    }

    private static boolean hasSilencer(ItemStack gunItem, GunData gunData) {
        final boolean[] found = {false};
        AttachmentDataUtils.getAllAttachmentData(gunItem, gunData, attachmentData -> {
            if (attachmentData.getModifier().containsKey(SilenceModifier.ID)) {
                found[0] = true;
            }
        });
        return found[0];
    }

    static int getCappedRadius(int baseRadius, float multiplier) {
        if (baseRadius <= 0 || !Float.isFinite(multiplier) || multiplier <= 0) return 0;
        return Math.min(Math.round(baseRadius * multiplier), GunConfig.MAX_GUN_SOUND_MOB_ANGER_DISTANCE);
    }

    private static void angerMobs(ServerPlayer player, int neutralRadius, int hostileRadius) {
        Level level = player.level();
        int searchRadius = Math.max(neutralRadius, hostileRadius);
        double neutralRadiusSqr = (double) neutralRadius * neutralRadius;
        double hostileRadiusSqr = (double) hostileRadius * hostileRadius;
        level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(searchRadius), mob -> shouldAnger(player, mob, neutralRadiusSqr, hostileRadiusSqr))
                .forEach(mob -> {
                    if (mob instanceof NeutralMob) {
                        mob.setLastHurtByMob(player);
                    } else {
                        mob.setTarget(player);
                    }
                });
    }

    private static boolean shouldAnger(ServerPlayer player, Mob mob, double neutralRadiusSqr, double hostileRadiusSqr) {
        if (!mob.isAlive() || mob.getTarget() != null) {
            return false;
        }
        if (mob.isAlliedTo(player) || !mob.canAttack(player)) {
            return false;
        }
        if (mob instanceof NeutralMob) {
            if (mob instanceof TamableAnimal tamable && tamable.isTame()) {
                return false;
            }
            return !(mob instanceof IronGolem ironGolem && ironGolem.isPlayerCreated()) && neutralRadiusSqr > 0 && mob.distanceToSqr(player) <= neutralRadiusSqr;
        }
        return mob instanceof Enemy && hostileRadiusSqr > 0 && mob.distanceToSqr(player) <= hostileRadiusSqr;
    }
}
