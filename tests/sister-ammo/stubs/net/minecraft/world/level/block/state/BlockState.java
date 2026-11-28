package net.minecraft.world.level.block.state;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
public final class BlockState {
    private final Block block;
    public float hardness;
    public final Set<TagKey<Block>> tags = new HashSet<>();
    public BlockState(Block block, float hardness) { this.block = block; this.hardness = hardness; }
    public Block getBlock() { return block; }
    public boolean is(TagKey<Block> tag) { return tags.contains(tag); }
    public float getDestroySpeed(Level level, BlockPos pos) { return hardness; }
}
