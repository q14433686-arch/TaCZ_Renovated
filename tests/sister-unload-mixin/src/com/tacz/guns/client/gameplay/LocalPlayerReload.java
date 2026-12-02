package com.tacz.guns.client.gameplay;
import net.minecraft.client.player.LocalPlayer;
public class LocalPlayerReload {
    private final LocalPlayer player;
    public LocalPlayerReload(LocalPlayerDataHolder data, LocalPlayer player) { this.player=player; }
    public void cancelReload() { } public void reload() { player.clientReloads++; }
}
