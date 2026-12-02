package com.tacz.guns.client.gameplay;
import net.minecraft.client.player.LocalPlayer;
public class LocalPlayerUnload {
    private final LocalPlayer player;
    public LocalPlayerUnload(LocalPlayerDataHolder data, LocalPlayer player) { this.player=player; }
    public void unloadAmmo() { player.clientUnloads++; }
}
