package com.tacz.guns.block.entity;

import com.tacz.guns.block.GunDisplayCaseBlock;
import com.tacz.guns.init.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Sister GunDisplayCaseBlockEntity port: static {@code TYPE} replaced by the NeoForge
 * deferred holder {@code ModBlocks.GUN_DISPLAY_CASE_BE} (holder type needed by
 * ModBlocks' DeferredRegister lambda, so the entity constructor reads it via {@code .get()}).
 */
public class GunDisplayCaseBlockEntity extends DisplayRackBlockEntity {
    public GunDisplayCaseBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.GUN_DISPLAY_CASE_BE.get(), pos, state, SLOTS_PER_FACE);
    }

    @Override
    public Direction getSlotFacing(BlockState state, int slot) {
        return state.getValue(GunDisplayCaseBlock.FACING);
    }

    @Override
    public boolean isGlowing() {
        return true;
    }
}
