package net.minecraft.client;
import java.util.*; import net.minecraft.client.multiplayer.ClientLevel; import net.minecraft.client.renderer.item.ItemModelResolver; import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart; import net.minecraft.core.*; import net.minecraft.util.RandomSource; import net.minecraft.world.entity.player.Player; import net.minecraft.world.level.block.state.BlockState; import net.minecraft.world.phys.*;
public class Minecraft {
 private static final Minecraft INSTANCE=new Minecraft(); public static Minecraft getInstance(){return INSTANCE;}
 public ClientLevel level; public Player player; public HitResult hitResult; public final Gui gui=new Gui(); public final Options options=new Options(); public final GameRenderer gameRenderer=new GameRenderer();
 public final ModelManager models=new ModelManager(); public ModelManager getModelManager(){return models;} public ItemModelResolver getItemModelResolver(){return new ItemModelResolver();} public Window getWindow(){return new Window();}
 public static class Gui { public Object screen(){return null;} } public static class Options { public CameraType getCameraType(){return new CameraType();} } public static class CameraType { public boolean isFirstPerson(){return true;} }
 public static class GameRenderer { public final Camera camera=new Camera(); public Camera mainCamera(){return camera;} } public static class Camera { public Vec3 pos=Vec3.ZERO; public Vec3 position(){return pos;} }
 public static class Window { public int getHeight(){return 1080;} }
 public static class ModelManager { public final BlockModels models=new BlockModels(); public BlockModels getBlockStateModelSet(){return models;} }
 public static class BlockModels { public final Model model=new Model(); public Model get(BlockState state){return model;} }
 public static class Model { public final List<BlockStateModelPart> parts=new ArrayList<>(); public void collectParts(RandomSource r,List<BlockStateModelPart> out){out.addAll(parts);} }
}
