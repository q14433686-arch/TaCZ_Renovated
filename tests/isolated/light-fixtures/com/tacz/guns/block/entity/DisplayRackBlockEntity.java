package com.tacz.guns.block.entity;
import java.util.*; import net.minecraft.client.multiplayer.ClientLevel; import net.minecraft.core.*; import net.minecraft.world.item.*; import net.minecraft.world.level.block.state.BlockState;
public class DisplayRackBlockEntity { public static final int SLOTS_PER_FACE=16; public final List<ItemStack> items=new ArrayList<>(); public final List<Direction> directions=new ArrayList<>(); public BlockPos pos=new BlockPos(0,0,0); public BlockState state=new BlockState(); public ClientLevel level; public int light; public boolean glow;
 public boolean isGlowing(){return glow;} public BlockState getBlockState(){return state;} public ClientLevel getLevel(){return level;} public BlockPos getBlockPos(){return pos;} public int slotCount(){return items.size();} public ItemStack getItem(int i){return items.get(i);} public Direction getSlotFacing(BlockState s,int i){return directions.get(i);} public int getRotation(int i){return 0;}
}
