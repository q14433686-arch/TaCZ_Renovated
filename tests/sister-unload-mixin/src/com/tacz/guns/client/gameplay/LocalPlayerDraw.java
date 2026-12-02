package com.tacz.guns.client.gameplay;
import net.minecraft.client.player.LocalPlayer; import net.minecraft.world.item.ItemStack;
public class LocalPlayerDraw {
    private final LocalPlayer player; public boolean readyToDraw;
    public LocalPlayerDraw(LocalPlayerDataHolder data, LocalPlayer player) { this.player=player; }
    public void draw(ItemStack stack) { player.draws++; }
}
