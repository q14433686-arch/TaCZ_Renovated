package com.tacz.guns.block.entity;

import com.tacz.guns.block.GunDisplayCaseBlock;
import com.tacz.guns.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 展示柜方块实体。NeoForge 适配：姊妹 {@code FabricBlockEntityTypeBuilder} TYPE 字段移除，
 * 构造用 {@code ModBlocks.GUN_DISPLAY_CASE_BE.get()}（经 ModBlocks.TILE_ENTITIES 注册）。
 * 展示柜单面 4×4 = {@link DisplayRackBlockEntity#SLOTS_PER_FACE} 格；恒发光（玻璃柜内置照明）。
 */
public class GunDisplayCaseBlockEntity extends DisplayRackBlockEntity {
    public GunDisplayCaseBlockEntity(BlockPos pos, BlockState state) { super(ModBlocks.GUN_DISPLAY_CASE_BE.get(), pos, state, SLOTS_PER_FACE); }
    @Override public Direction getSlotFacing(BlockState state, int slot) { return state.getValue(GunDisplayCaseBlock.FACING); }
    @Override public boolean isGlowing() { return true; }
}
