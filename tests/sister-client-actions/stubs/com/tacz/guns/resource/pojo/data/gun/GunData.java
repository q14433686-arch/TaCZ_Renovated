package com.tacz.guns.resource.pojo.data.gun;
import com.tacz.guns.api.item.gun.FireMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
public class GunData {
    public Bolt bolt = Bolt.OPEN_BOLT;
    public int burstCount = 3;
    public long period = 50;
    public boolean heat, forceReload, forceBolt, unloadAllowed = true;
    public boolean isForceAimExitOnReload() { return forceReload; }
    public boolean isForceAimExitOnBolt() { return forceBolt; }
    public boolean blocksAim(boolean reloading, boolean bolting) { return forceReload && reloading || forceBolt && bolting; }
    public float getAimTime() { return 0.2f; }
    public ChargeData getChargeData(FireMode mode) { return null; }
    public Bolt getBolt() { return bolt; }
    public boolean hasHeatData() { return heat; }
    public long getBurstShootInterval() { return period; }
    public Burst getBurstData() { return new Burst(burstCount); }
    public long getShootInterval(LocalPlayer player, FireMode mode, ItemStack stack) { return 100; }
    public record Burst(int count) { public int getCount() { return count; } public float getMinInterval() { return 0.2f; } }
}
