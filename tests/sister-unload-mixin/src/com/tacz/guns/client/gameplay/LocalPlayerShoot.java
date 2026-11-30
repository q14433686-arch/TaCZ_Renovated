package com.tacz.guns.client.gameplay;
import net.minecraft.client.player.LocalPlayer; import com.tacz.guns.api.entity.ShootResult;
public class LocalPlayerShoot { public LocalPlayerShoot(LocalPlayerDataHolder data, LocalPlayer player) { }
    public ShootResult shoot() { return ShootResult.SUCCESS; } public long getClientShootCoolDown() { return 0; }
    public boolean chargeShoot(boolean value) { return value; }
}
