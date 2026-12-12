package net.minecraft.client.player;
import net.minecraft.client.multiplayer.ClientPacketListener;
public class LocalPlayer extends AbstractClientPlayer {
 public ClientPacketListener connection; public boolean gameMaster;
 public boolean canUseGameMasterBlocks() { return gameMaster; }
}
