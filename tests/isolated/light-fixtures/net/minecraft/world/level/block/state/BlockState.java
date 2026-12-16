package net.minecraft.world.level.block.state;
import net.minecraft.core.BlockPos; import net.minecraft.world.level.block.Block;
public class BlockState { public Block block=new Block(); public boolean air=true; public boolean locked=false;
 public boolean isAir(){return air;} public long getSeed(BlockPos p){return 1;} public Block getBlock(){return block;} public Boolean getValue(Object property){return locked;}
}
