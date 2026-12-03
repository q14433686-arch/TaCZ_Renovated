package com.tacz.guns.client.init;

import com.tacz.guns.block.entity.GunPegboardBlockEntity;
import com.tacz.guns.init.ModBlocks;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

import java.util.List;

/**
 * 挂板（枪械挂板 / 荧光挂板）的染色来源：按方块实体的颜色给整块模型上色。
 *
 * <p>姊妹线用 Fabric 的 {@code BlockColorRegistry} + {@code FabricBlockGetter#getBlockEntityRenderData}。
 * NeoForge 的对应物是 {@link RegisterColorHandlersEvent.BlockTintSources}（同一个
 * {@code BlockColors#register(List, Block...)} 入口）；没有「渲染数据快照」这层接口，
 * 这里改为从区块渲染区域的 {@link BlockGetter} 取方块实体，并且只读它的 int 颜色
 * —— 与姊妹线 {@code getRenderData()} 的「不可变快照」纪律一致，不碰背包等可变状态。
 * 视图不是 {@code BlockGetter} 时返回 -1（不上色），不会崩。
 */
public final class GunPegboardColors {
    private GunPegboardColors() {}

    public static void register(RegisterColorHandlersEvent.BlockTintSources event) {
        event.register(List.of(new BlockTintSource() {
            @Override
            public int color(BlockState state) {
                return -1;
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter view, BlockPos pos) {
                if (view instanceof BlockGetter getter
                        && getter.getBlockEntity(pos) instanceof GunPegboardBlockEntity peg) {
                    Integer rgb = peg.getRenderData();
                    return rgb != null && rgb >= 0 ? 0xff000000 | rgb : -1;
                }
                return -1;
            }
        }), ModBlocks.GUN_PEGBOARD.get(), ModBlocks.GLOW_GUN_PEGBOARD.get());
    }
}
