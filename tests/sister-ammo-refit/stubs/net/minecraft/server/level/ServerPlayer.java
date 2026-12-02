package net.minecraft.server.level;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
public class ServerPlayer extends net.minecraft.world.entity.player.Player {
 public final Connection connection=new Connection();
 public static class Connection {
  public boolean channel=true;
  public boolean hasChannel(CustomPacketPayload.Type<?> type){return channel;}
 }
}
