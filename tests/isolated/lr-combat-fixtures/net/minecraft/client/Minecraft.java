package net.minecraft.client;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.player.LocalPlayer;
public class Minecraft {
 private static final Minecraft INSTANCE=new Minecraft();
 public LocalPlayer player; public GameMode gameMode=new GameMode();
 public final Options options=new Options();
 public static Minecraft getInstance(){return INSTANCE;}
 public static class Options {
  public KeyMapping keyAttack=new KeyMapping(InputConstants.Type.MOUSE.getOrCreate(InputConstants.MOUSE_BUTTON_LEFT));
  public KeyMapping keyUse=new KeyMapping(InputConstants.Type.MOUSE.getOrCreate(InputConstants.MOUSE_BUTTON_RIGHT));
 }
 public static class GameMode {public int carried; public void ensureHasSentCarriedItem(){carried++;}}
}
