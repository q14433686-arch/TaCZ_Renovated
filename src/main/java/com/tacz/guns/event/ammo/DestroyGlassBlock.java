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
 * 子弹命中方块时按配置 {@code DestroyGlass} + {@code DestroyBlocks} + {@code DestroyBlockHardnessThreshold} 击碎它。
 *
 * <p>{@code AmmoHitBlockEvent} 发布点与本仓 {@link BellRing} 相同
 * （{@code EntityKineticBullet#onHitBlock}，游戏总线、仅服务端）。
 * 摧毁判定改用 {@link AmmoBlockConfigRead#canDestroy}（支持方块 ID 与 #tag 前缀）+ 硬度阈值；
 * {@code BlockState#getDestroySpeed(BlockGetter, BlockPos)} 继承自 {@code BlockBehaviour.BlockStateBase}
 * （1.21.11 javap 证实）。{@code DestroyGlass} 名称保留兼容，语义扩展为「允许击碎 DestroyBlocks 所列方块」。</p>
 */
@EventBusSubscriber(modid = GunMod.MOD_ID)
public class DestroyGlassBlock {
    @SubscribeEvent
    public static void onAmmoHitBlock(AmmoHitBlockEvent event) {
        if (!AmmoConfig.DESTROY_GLASS.get()) {
            return;
        }
        Level level = event.getLevel();
        BlockState state = event.getState();
        BlockPos pos = event.getHitResult().getBlockPos();
        float hardness = state.getDestroySpeed(level, pos);
        if (hardness < 0 || hardness > AmmoConfig.DESTROY_BLOCK_HARDNESS_THRESHOLD.get()) {
            return;
        }
        EntityKineticBullet ammo = event.getAmmo();
        if (AmmoBlockConfigRead.canDestroy(state)) {
            level.destroyBlock(pos, false, ammo.getOwner());
        }
    }
}
