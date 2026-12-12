package net.minecraft.client.player;
import net.minecraft.client.multiplayer.ClientPacketListener;
public class LocalPlayer extends AbstractClientPlayer {
 public ClientPacketListener connection; public boolean gameMaster; public Object containerMenu;
 public boolean canUseGameMasterBlocks() { return gameMaster; }
}
