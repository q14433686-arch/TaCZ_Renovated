package com.tacz.guns.api.client.gameplay;
import net.minecraft.client.player.LocalPlayer;
import com.tacz.guns.client.gameplay.LocalPlayerDataHolder;
public interface IClientPlayerGunOperator {
    static IClientPlayerGunOperator fromLocalPlayer(LocalPlayer player) { return player; }
    LocalPlayerDataHolder getDataHolder();
    void bolt();
    void aim(boolean value);
}
