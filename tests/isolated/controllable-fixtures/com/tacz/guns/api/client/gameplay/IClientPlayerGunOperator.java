package com.tacz.guns.api.client.gameplay;
import net.minecraft.client.player.LocalPlayer;
public interface IClientPlayerGunOperator {
    boolean isAim();
    static IClientPlayerGunOperator fromLocalPlayer(LocalPlayer player) { return () -> player.aiming; }
}
