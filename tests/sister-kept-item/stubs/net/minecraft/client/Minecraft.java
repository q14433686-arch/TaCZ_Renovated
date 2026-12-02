package net.minecraft.client; import net.minecraft.client.player.LocalPlayer; import net.minecraft.client.renderer.ItemInHandRenderer;
public class Minecraft { private static final Minecraft INSTANCE=new Minecraft(); public static Minecraft getInstance(){return INSTANCE;} public LocalPlayer player; public final Options options=new Options();
 public Dispatcher getEntityRenderDispatcher(){return new Dispatcher();} public static class Dispatcher { public ItemInHandRenderer getItemInHandRenderer(){return new ItemInHandRenderer();} }
 public static class Options { public CameraType getCameraType(){return new CameraType();} } public static class CameraType { public boolean isFirstPerson(){return true;} } }
