package com.tacz.guns.event.ammo;

import com.tacz.guns.GunMod;
import com.tacz.guns.api.event.server.AmmoHitBlockEvent;
import com.tacz.guns.config.common.AmmoConfig;
import com.tacz.guns.config.util.AmmoBlockConfigRead;
import com.tacz.guns.entity.EntityKineticBullet;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/**
 * Apply the 1.2 configurable ID/tag and hardness rules to direct bullet hits.
 * AmmoHitBlockEvent is posted on the server's NeoForge game bus.
 */
@EventBusSubscriber(modid = GunMod.MOD_ID)
public class DestroyGlassBlock {
    @SubscribeEvent
    public static void onAmmoHitBlock(AmmoHitBlockEvent event) {
        if (!AmmoConfig.DESTROY_GLASS.get()) return;
        Level level = event.getLevel();
        BlockState state = event.getState();
        BlockPos pos = event.getHitResult().getBlockPos();
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness >= 0 && hardness <= AmmoConfig.DESTROY_BLOCK_HARDNESS_THRESHOLD.get()
                && AmmoBlockConfigRead.canDestroy(state)) {
            EntityKineticBullet ammo = event.getAmmo();
            level.destroyBlock(pos, false, ammo.getOwner());
        }
    }
}
