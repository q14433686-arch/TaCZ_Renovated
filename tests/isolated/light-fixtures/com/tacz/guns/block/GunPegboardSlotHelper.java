package com.tacz.guns.block;
import net.minecraft.world.level.block.state.BlockState; import net.minecraft.core.BlockPos; import net.minecraft.world.phys.*;
public class GunPegboardSlotHelper {
    public static int aimed=-1;
    public static int getSlot(BlockState s,BlockPos p,Vec3 v){return aimed;}
    public static AABB getSlotAabb(BlockState s,BlockPos p,int slot){return new AABB(slot);}
}
