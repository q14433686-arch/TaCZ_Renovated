package com.tacz.guns.client.init;

import com.tacz.guns.block.GunPegboardBlock;
import com.tacz.guns.init.ModBlocks;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

import java.util.List;

/**
 * 枪架染色。
 *
 * <p>26.2 适配：Fabric {@code BlockColorRegistry} + {@code RenderDataBlockEntity}
 * （区块网格线程读取方块实体渲染数据）在 NeoForge 没有对应设施。
 * 本线把染色写进方块状态 {@link GunPegboardBlock#COLOR}，着色器只读状态，
 * 天然线程安全，也不依赖方块实体是否已加载。</p>
 */
public final class GunPegboardColors {
    private GunPegboardColors() {}

    public static void register(RegisterColorHandlersEvent.BlockTintSources event) {
        event.register(List.of(new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return tint(state);
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter view, BlockPos pos) {
                return tint(state);
            }

            private int tint(BlockState state) {
                int rgb = state.getOptionalValue(GunPegboardBlock.COLOR).orElse(GunPegboardBlock.NO_COLOR);
                return rgb == GunPegboardBlock.NO_COLOR ? -1 : 0xff000000 | rgb;
            }
        }), ModBlocks.GUN_PEGBOARD.get(), ModBlocks.GLOW_GUN_PEGBOARD.get());
    }
}
