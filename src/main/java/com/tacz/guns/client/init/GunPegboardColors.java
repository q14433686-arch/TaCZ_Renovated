package com.tacz.guns.client.init;

import com.tacz.guns.GunMod;
import com.tacz.guns.block.entity.GunPegboardBlockEntity;
import com.tacz.guns.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * Sister GunPegboardColors port: Fabric registered a {@code BlockTintSource} that read the
 * chunk-mesher color snapshot ({@code FabricBlockGetter.getBlockEntityRenderData}, fed by
 * {@code RenderDataBlockEntity#getRenderData}). NeoForge has no render-data attachment
 * equivalent, so the block tint reads {@link GunPegboardBlockEntity#getColor()} directly
 * from the {@link RegisterColorHandlersEvent.Block} callback - the mesher's client render
 * thread sees the same synced int field. Benign race documented in
 * {@code docs/records/SISTER_120_PARITY_GAPS_20261210.md}: a color change racing a chunk
 * mesh build shows one stale tint until the next rebuild (the BE sync already triggers
 * {@code changedAndSync} + block update).
 */
@EventBusSubscriber(modid = GunMod.MOD_ID, value = Dist.CLIENT)
public final class GunPegboardColors {
    private GunPegboardColors() {}

    @SubscribeEvent
    public static void onRegisterBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((BlockState state, net.minecraft.world.level.BlockAndTintGetter level, BlockPos pos, int tintIndex) -> {
            if (level != null && pos != null && level.getBlockEntity(pos) instanceof GunPegboardBlockEntity board) {
                int rgb = board.getColor();
                if (rgb >= 0) {
                    return 0xff000000 | rgb;
                }
            }
            return -1;
        }, ModBlocks.GUN_PEGBOARD.get(), ModBlocks.GLOW_GUN_PEGBOARD.get());
    }
}
