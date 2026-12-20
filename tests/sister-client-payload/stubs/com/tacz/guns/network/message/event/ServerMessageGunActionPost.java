package com.tacz.guns.network.message.event;
import net.minecraft.world.item.ItemStack;
/** Client-handler double for the production post-action payload (record accessors only). */
public class ServerMessageGunActionPost {
    public enum Kind { FIRE, FINISH_RELOAD }
    private final Kind kind;
    private final int entityId;
    private final ItemStack stack;
    public ServerMessageGunActionPost(Kind kind, int entityId, ItemStack stack) {
        this.kind = kind;
        this.entityId = entityId;
        this.stack = stack;
    }
    public Kind kind() { return kind; }
    public int entityId() { return entityId; }
    public ItemStack stack() { return stack; }
}
