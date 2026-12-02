package com.tacz.guns.api.event.common;
import com.tacz.guns.api.LogicalSide;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
public class GunReloadEvent {
    private boolean canceled;
    public GunReloadEvent(LocalPlayer player, ItemStack stack, LogicalSide side) { }
    public boolean isCanceled() { return canceled; }
    public void setCanceled(boolean value) { canceled = value; }
}
