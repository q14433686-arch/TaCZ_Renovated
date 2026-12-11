package com.tacz.guns.client.init;

import com.tacz.guns.GunMod;
import com.tacz.guns.block.entity.GunPegboardBlockEntity;
import com.tacz.guns.init.ModBlocks;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

import java.util.List;

/**
 * Sister GunPegboardColors port: Fabric registered a {@code BlockTintSource} list whose
 * world callback read the chunk-mesher color snapshot ({@code FabricBlockGetter
 * .getBlockEntityRenderData}, fed by {@code RenderDataBlockEntity#getRenderData}). NeoForge
 * 26.2 has no render-data attachment equivalent, so the tint source reads
 * {@link GunPegboardBlockEntity#getColor()} directly from the synced int field on the
 * mesher's client render thread. Benign race documented in
 * {@code docs/records/SISTER_120_PARITY_GAPS_20261210.md}: a color change racing a chunk
 * mesh build shows one stale tint until the next rebuild ({@code changedAndSync} + block
 * update already trigger remeshing).
 *
 * <p>26.2 color API: {@link RegisterColorHandlersEvent.BlockTintSources} +
 * vanilla {@link BlockTintSource} ({@code color} for the static/item form, always
 * {@code -1} = white here because the item definition's {@code minecraft:dye} tint reads
 * the {@code dyed_color} component itself; {@code colorInWorld} supplies the ARGB tint,
 * {@code -1} = white/no tint).</p>
 */
@EventBusSubscriber(modid = GunMod.MOD_ID, value = Dist.CLIENT)
public final class GunPegboardColors {
    private GunPegboardColors() {}

    @SubscribeEvent
    public static void onRegisterBlockColors(RegisterColorHandlersEvent.BlockTintSources event) {
        event.register(List.of(new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return -1;
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                if (level.getBlockEntity(pos) instanceof GunPegboardBlockEntity board) {
                    int rgb = board.getColor();
                    if (rgb >= 0) {
                        return 0xff000000 | rgb;
                    }
                }
                return -1;
            }
        }), ModBlocks.GUN_PEGBOARD.get(), ModBlocks.GLOW_GUN_PEGBOARD.get());
    }
}
