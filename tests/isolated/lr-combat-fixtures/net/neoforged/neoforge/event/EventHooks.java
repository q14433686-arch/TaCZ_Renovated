package net.neoforged.neoforge.event;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class EventHooks {
    public static int destroyed;
    public static ItemStack lastStack;
    public static InteractionHand lastHand;
    public static void onPlayerDestroyItem(Player player, ItemStack stack, InteractionHand hand) {
        destroyed++;
        lastStack = stack;
        lastHand = hand;
    }
    public static void reset() { destroyed = 0; lastStack = null; lastHand = null; }
}
