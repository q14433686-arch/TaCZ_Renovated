package com.tacz.guns.network.message.event;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
/** Records post-action notifications instead of touching the network. */
public class ServerMessageGunActionPost {
    public enum Kind { FIRE, FINISH_RELOAD }
    public static int fireNotifications;
    public static int finishReloadNotifications;
    public static void notifyClients(Kind kind, LivingEntity shooter, ItemStack gun) {
        if (kind == Kind.FIRE) fireNotifications++; else finishReloadNotifications++;
    }
    public static void reset() { fireNotifications = 0; finishReloadNotifications = 0; }
}
