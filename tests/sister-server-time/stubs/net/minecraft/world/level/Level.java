package net.minecraft.world.level;
import net.minecraft.server.MinecraftServer;
public class Level {
 public boolean client;
 public MinecraftServer getServer(){return new MinecraftServer();}
 public boolean isClientSide(){return client;}
}
