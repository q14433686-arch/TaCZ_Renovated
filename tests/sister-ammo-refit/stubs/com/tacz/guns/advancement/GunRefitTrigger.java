package com.tacz.guns.advancement;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
/** Records refit advancement triggers instead of touching the criterion registry. */
public class GunRefitTrigger {
    public static final GunRefitTrigger INSTANCE = new GunRefitTrigger();
    public static int triggers;
    public static ItemStack lastBefore;
    public static ItemStack lastAfter;
    public void trigger(ServerPlayer player, ItemStack before, ItemStack after) {
        triggers++;
        lastBefore = before;
        lastAfter = after;
    }
    public static void reset() { triggers = 0; lastBefore = null; lastAfter = null; }
}
