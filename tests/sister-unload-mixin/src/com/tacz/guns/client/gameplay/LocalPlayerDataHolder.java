package com.tacz.guns.client.gameplay;
import net.minecraft.client.player.LocalPlayer;
public class LocalPlayerDataHolder {
    public boolean autoReloadSuppressed, isCharging, locked; public float chargeProgress;
    public int resets, lockTicks;
    public LocalPlayerDataHolder(LocalPlayer player) { }
    public boolean isTimedStateLocked() { return locked; }
    public void tickStateLock() { lockTicks++; }
    public void reset() { resets++; autoReloadSuppressed=false; }
}
