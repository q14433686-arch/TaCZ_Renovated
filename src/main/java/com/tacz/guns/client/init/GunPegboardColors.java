package com.tacz.guns.client.init;

import com.tacz.guns.init.ModBlocks;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

import java.util.List;

/**
 * 挂板染色：颜色来自方块实体的渲染数据（{@code getRenderData()}），
 * 26.2 里通过 {@link RegisterColorHandlersEvent.BlockTintSources} 注册，而不是 Fabric 的
 * {@code BlockColorRegistry}。Fabric 的 {@code getBlockEntityRenderData} 在本线不存在，
 * 这里直接查方块实体并读其颜色。
 */
public final class GunPegboardColors {
    private GunPegboardColors() {
    }

    public static void register(RegisterColorHandlersEvent.BlockTintSources event) {
        event.register(List.of(new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return -1;
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter view, BlockPos pos) {
                if (view.getBlockEntity(pos) instanceof com.tacz.guns.block.entity.GunPegboardBlockEntity pegboard) {
                    int rgb = pegboard.getColor();
                    return rgb >= 0 ? 0xff000000 | rgb : -1;
                }
                return -1;
            }
        }), ModBlocks.GUN_PEGBOARD.get(), ModBlocks.GLOW_GUN_PEGBOARD.get());
    }
}
