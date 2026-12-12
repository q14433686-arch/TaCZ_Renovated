package net.minecraft.client.multiplayer;
import java.util.*; import net.minecraft.core.*; import net.minecraft.world.phys.*; import net.minecraft.world.level.block.state.BlockState;
/** Records all synthetic world reads; throws if production submit accidentally performs one. */
public class ClientLevel {
 public boolean forbidReads; public int reads,clips,brightness; public long tick=1; public BlockState state=new BlockState(); public Runnable onClip;
 public final Map<BlockPos,Object> blockEntities=new HashMap<>(); public Object getBlockEntity(BlockPos p){touch();return blockEntities.get(p);}
 public java.util.function.Function<Vec3,BlockHitResult> hit=target -> new BlockHitResult(HitResult.Type.MISS,new BlockPos(0,0,0),Direction.UP,target);
 public void touch(){if(forbidReads)throw new AssertionError("world read after extraction");reads++;}
 public long getGameTime(){touch();return tick;} public int getMaxLocalRawBrightness(BlockPos p){touch();return brightness;}
 public BlockState getBlockState(BlockPos p){touch();return state;} public Object getEntity(int id){touch();return null;}
 public <T>List<T> getEntitiesOfClass(Class<T> c,AABB box){touch();return List.of();}
 public BlockHitResult clip(Vec3 from,Vec3 to){touch();clips++; if(onClip!=null){var task=onClip;onClip=null;task.run();} return hit.apply(to);}
}
