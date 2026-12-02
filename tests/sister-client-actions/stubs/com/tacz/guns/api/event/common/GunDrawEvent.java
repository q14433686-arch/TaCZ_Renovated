package com.tacz.guns.api.event.common;
import com.tacz.guns.api.LogicalSide;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
public class GunDrawEvent {
    public GunDrawEvent(LocalPlayer player, ItemStack previous, ItemStack current, LogicalSide side) { }
}
