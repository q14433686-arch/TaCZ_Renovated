package net.minecraft.client;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
public final class Minecraft {
 private static final Minecraft INSTANCE=new Minecraft();
 public LocalPlayer player; public Entity camera; public ClientLevel level; public final Options options=new Options();
 public static Minecraft getInstance() { return INSTANCE; }
 public Entity getCameraEntity() { return camera; }
 public ClientPacketListener getConnection() { return player == null ? null : player.connection; }
 public static class Options { public Toggle operatorItemsTab() { return new Toggle(); } }
 public static class Toggle { public boolean get() { return true; } }
}
