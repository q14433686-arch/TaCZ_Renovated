package com.tacz.guns.api.client.gameplay;
import net.minecraft.client.player.LocalPlayer;
import com.tacz.guns.client.gameplay.LocalPlayerDataHolder;
public interface IClientPlayerGunOperator {
    static IClientPlayerGunOperator fromLocalPlayer(LocalPlayer player) { return player; }
    LocalPlayerDataHolder getDataHolder();
    void bolt();
    void aim(boolean value);
    default void unloadAmmo() { }
    default void reload() { }
    default long getClientShootCoolDown() { return 0; }
}
