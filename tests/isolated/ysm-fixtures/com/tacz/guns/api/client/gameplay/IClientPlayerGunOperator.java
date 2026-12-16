package com.tacz.guns.api.client.gameplay;
import net.minecraft.client.player.LocalPlayer;
public interface IClientPlayerGunOperator {
 long getClientShootCoolDown();
 static IClientPlayerGunOperator fromLocalPlayer(LocalPlayer player) { return (IClientPlayerGunOperator)player; }
}
