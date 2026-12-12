package net.minecraft.client.player;
import net.minecraft.world.item.ItemStack;
public final class LocalPlayer {
    public boolean spectator, passenger, aiming;
    public ItemStack mainHand = new ItemStack(new Object());
    public boolean isSpectator() { return spectator; }
    public boolean isPassenger() { return passenger; }
    public ItemStack getMainHandItem() { return mainHand; }
}
