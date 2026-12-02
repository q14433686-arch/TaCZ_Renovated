package com.tacz.guns.api.event.common;
import com.tacz.guns.api.LogicalSide;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
public class GunShootEvent {
    public GunShootEvent(LocalPlayer player, ItemStack stack, LogicalSide side) { }
    public boolean isCanceled() { return false; }
}
