package com.tacz.guns.network.message;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.entity.shooter.ShooterDataHolder;
import com.tacz.guns.network.NetworkHandler;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.tacz.guns.resource.pojo.data.gun.FeedType;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/** Production C2S payload plus actual gun and settlement, with server/network doubles. */
public final class GunUnloadPayloadTest {
    private static final Identifier GUN = Identifier.parse("fixture:gun");
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
    private static final class Gun extends AbstractGunItem {
        int ammo = 3; boolean chamber = true;
        Gun() { super(new Item.Properties()); }
        @Override public Identifier getGunId(ItemStack stack) { return GUN; }
        @Override public int getCurrentAmmoCount(ItemStack stack) { return ammo; }
        @Override public void setCurrentAmmoCount(ItemStack stack,int value) { ammo=value; }
        @Override public boolean hasBulletInBarrel(ItemStack stack) { return chamber; }
        @Override public void setBulletInBarrel(ItemStack stack,boolean value) { chamber=value; }
        @Override public boolean useDummyAmmo(ItemStack stack) { return false; }
        @Override public int getDummyAmmoAmount(ItemStack stack) { return 0; }
        @Override public void addDummyAmmoAmount(ItemStack stack,int count) { }
        @Override public ItemStack getAttachment(ItemStack stack, AttachmentType type) { return ItemStack.EMPTY; }
        @Override public void installAttachment(ItemStack stack,ItemStack item) { }
        @Override public void unloadAttachment(ItemStack stack,AttachmentType type) { }
        @Override public boolean startBolt(ShooterDataHolder data,ItemStack stack,LivingEntity shooter) { return true; }
        @Override public boolean tickBolt(ShooterDataHolder data,ItemStack stack,LivingEntity shooter) { return false; }
        @Override public void shoot(ShooterDataHolder data,ItemStack stack,Supplier<Float> pitch,Supplier<Float> yaw,LivingEntity shooter) { }
        @Override public boolean startReload(ShooterDataHolder data,ItemStack stack,LivingEntity shooter) { return true; }
        @Override public ReloadState tickReload(ShooterDataHolder data,ItemStack stack,LivingEntity shooter) { return new ReloadState(); }
        @Override public void interruptReload(ShooterDataHolder data,ItemStack stack,LivingEntity shooter) { }
        @Override public void fireSelect(ShooterDataHolder data,ItemStack stack) { }
        @Override public void melee(ShooterDataHolder data,LivingEntity shooter,ItemStack stack) { }
    }
    private static final class Context implements IPayloadContext {
        final ServerPlayer player = new ServerPlayer(); final Queue<Runnable> queue = new ArrayDeque<>();
        @Override public Player player() { return player; }
        @Override public CompletableFuture<Void> enqueueWork(Runnable task) { queue.add(task); return new CompletableFuture<>(); }
        void drain() { while (!queue.isEmpty()) queue.remove().run(); }
    }
    private static final class Fixture {
        final Context context = new Context(); final ServerPlayer player = context.player;
        final Gun gun = new Gun(); final ItemStack stack = new ItemStack(gun);
        Fixture() {
            TimelessAPI.gunAvailable = true; TimelessAPI.ammoAvailable = true;
            TimelessAPI.INDEX.unloadAllowed = true; TimelessAPI.INDEX.data.bolt = Bolt.CLOSED_BOLT;
            TimelessAPI.INDEX.data.reload.type = FeedType.MAGAZINE; TimelessAPI.INDEX.data.reload.infinite = false;
            NetworkHandler.sent = 0; NetworkHandler.last = null;
            player.inventory.setItem(0, stack);
            player.unloadHook = () -> gun.unloadAmmo(stack, player, true, -1);
        }
        void send(int slot, Identifier id) { ClientMessagePlayerUnloadGun.handle(new ClientMessagePlayerUnloadGun(slot,id), context); }
        void request(int slot, Identifier id) { send(slot,id); context.drain(); }
    }
    public static void main(String[] args) {
        Fixture success = new Fixture(); success.send(0,GUN);
        check(success.gun.ammo == 3 && success.context.queue.size() == 1 && NetworkHandler.sent == 0,
                "network thread queues without changing the inventory");
        success.context.drain();
        check(success.gun.ammo == 0 && !success.gun.chamber && success.player.inventory.ammoInserted == 4
                        && success.player.inventoryMenu.broadcasts == 1 && NetworkHandler.sent == 1
                        && NetworkHandler.last instanceof ServerMessageGunUnload,
                "valid request settles server-side, synchronizes inventory and confirms once");

        Fixture stale = new Fixture(); stale.send(0,GUN);
        stale.player.inventory.selected = 1; stale.context.drain();
        check(stale.gun.ammo == 3 && NetworkHandler.sent == 0 && stale.player.inventoryMenu.broadcasts == 0
                        && stale.player.messages.contains("message.tacz.unload.cannot"),
                "selected slot is rechecked when queued work executes");

        Fixture spoof = new Fixture();
        spoof.request(-1,GUN); spoof.request(9,GUN); spoof.request(1,GUN);
        spoof.request(0,Identifier.parse("fixture:other")); spoof.request(0,null);
        spoof.player.alive=false; spoof.request(0,GUN); spoof.player.alive=true;
        spoof.player.spectator=true; spoof.request(0,GUN); spoof.player.spectator=false;
        spoof.player.inventory.setItem(0, ItemStack.EMPTY); spoof.request(0,GUN);
        check(spoof.gun.ammo == 3 && NetworkHandler.sent == 0 && spoof.player.inventoryMenu.broadcasts == 0
                        && spoof.player.messages.size() == 8,
                "invalid slot, id, life state or held item cannot reach the operator");

        Fixture unsupported = new Fixture(); TimelessAPI.INDEX.unloadAllowed = false; unsupported.request(0,GUN);
        check(unsupported.gun.ammo == 3 && unsupported.player.messages.contains("message.tacz.unload.unsupported"),
                "server index, not client assertion, controls capability");
        TimelessAPI.INDEX.unloadAllowed = true; TimelessAPI.INDEX.data.reload.type = FeedType.INVENTORY;
        unsupported.request(0,GUN);
        check(unsupported.gun.ammo == 3 && unsupported.player.messages.size() == 2,
                "direct-feed weapons are rejected independently of a capability hint");

        Fixture missing = new Fixture(); TimelessAPI.gunAvailable=false; missing.request(0,GUN);
        check(missing.gun.ammo == 3 && missing.player.messages.contains("message.tacz.unload.cannot"),
                "missing authoritative index cannot execute the request");
        Fixture empty = new Fixture(); empty.gun.ammo=0; empty.gun.chamber=true;
        TimelessAPI.INDEX.data.bolt=Bolt.OPEN_BOLT; empty.request(0,GUN);
        check(empty.gun.chamber && empty.player.messages.contains("message.tacz.unload.no_ammo")
                        && empty.player.inventoryMenu.broadcasts == 0 && NetworkHandler.sent == 0,
                "open-bolt stray chamber bit is not counted as loaded ammo");

        Fixture rejected = new Fixture(); rejected.player.unloadHook = () -> { }; rejected.request(0,GUN);
        check(rejected.gun.ammo == 3 && rejected.player.inventoryMenu.broadcasts == 1 && NetworkHandler.sent == 0
                        && rejected.player.messages.contains("message.tacz.unload.cannot"),
                "an action rejected by authoritative state gets no success confirmation");
        Fixture noChannel = new Fixture(); noChannel.player.connection.channel = false; noChannel.request(0,GUN);
        check(noChannel.gun.ammo == 0 && !noChannel.gun.chamber && NetworkHandler.sent == 0,
                "server never sends the optional confirmation to a peer without its channel");
        System.out.println("Production unload C2S payload validation and confirmation passed against server doubles");
    }
}
