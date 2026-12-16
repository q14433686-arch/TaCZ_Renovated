package net.minecraft.client.renderer.state.level;
import java.util.*; import net.minecraft.client.renderer.entity.state.EntityRenderState; import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState; import net.minecraft.util.context.ContextKey;
public class LevelRenderState {
 public CameraRenderState cameraRenderState=new CameraRenderState(); public final List<EntityRenderState> entityRenderStates=new ArrayList<>(); public final List<BlockEntityRenderState> blockEntityRenderStates=new ArrayList<>();
 private final Map<ContextKey<?>,Object> data=new IdentityHashMap<>();
 @SuppressWarnings("unchecked") public <T>T getRenderData(ContextKey<T> k){return (T)data.get(k);} public <T>void setRenderData(ContextKey<T> k,T v){if(v==null)data.remove(k);else data.put(k,v);}
 public void reset(){data.clear();entityRenderStates.clear();blockEntityRenderStates.clear();}
}
