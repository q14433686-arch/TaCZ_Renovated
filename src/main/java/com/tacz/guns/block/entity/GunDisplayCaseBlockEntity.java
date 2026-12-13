package com.tacz.guns.block.entity;

import com.tacz.guns.block.GunDisplayCaseBlock;
import com.tacz.guns.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Set;

public class GunDisplayCaseBlockEntity extends DisplayRackBlockEntity {
    /** 26.2：BE 类型自注册，由 ModBlocks 引用。 */
    public static final BlockEntityType<GunDisplayCaseBlockEntity> TYPE = new BlockEntityType<>(
            GunDisplayCaseBlockEntity::new, java.util.Set.of(ModBlocks.GUN_DISPLAY_CASE));


    public GunDisplayCaseBlockEntity(BlockPos pos, BlockState state) { super(TYPE, pos, state, SLOTS_PER_FACE); }
    @Override public Direction getSlotFacing(BlockState state, int slot) { return state.getValue(GunDisplayCaseBlock.FACING); }
    @Override public boolean isGlowing() { return true; }
}
