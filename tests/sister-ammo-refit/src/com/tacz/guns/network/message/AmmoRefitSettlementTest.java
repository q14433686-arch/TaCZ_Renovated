package com.tacz.guns.network.message;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.item.IAttachment;
import com.tacz.guns.api.item.ammo.AmmoSource;
import com.tacz.guns.api.item.ammo.AmmoSourceRegistry;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.entity.shooter.ShooterDataHolder;
import com.tacz.guns.network.NetworkHandler;
import com.tacz.guns.resource.modifier.AttachmentPropertyManager;
import com.tacz.guns.resource.pojo.data.gun.FeedType;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.function.Supplier;

/** Actual refit handlers, gun refund and source registry against game/network doubles. */
public final class AmmoRefitSettlementTest {
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class Source implements AmmoSource {
        int accepted, refundCalls, limit = Integer.MAX_VALUE;
        @Override public boolean hasAmmo(LivingEntity shooter, ItemStack gun) { return true; }
        @Override public int consumeAmmo(LivingEntity shooter, ItemStack gun, int requested) { return requested; }
        @Override public int returnAmmo(LivingEntity shooter, ItemStack gun, int offered) {
            refundCalls++;
            int returned = Math.min(limit, offered);
            accepted += returned;
            return returned;
        }
    }

    private static final class Attachment extends Item implements IAttachment {
        final AmmoSource source;
        Attachment(AmmoSource source) { this.source = source; }
        @Override public AttachmentType getType(ItemStack stack) { return AttachmentType.EXTENDED_MAG; }
        @Override public Identifier getAttachmentId(ItemStack stack) { return Identifier.parse("fixture:mag"); }
    }

    private static final class Gun extends AbstractGunItem {
        int magazine = 8, dummyReserve;
        boolean dummy, rejectRemoval, locked;
        ItemStack attachment = ItemStack.EMPTY;
        Gun() { super(new Item.Properties()); }
        @Override public Identifier getGunId(ItemStack stack) { return Identifier.parse("fixture:gun"); }
        @Override public int getCurrentAmmoCount(ItemStack stack) { return magazine; }
        @Override public void setCurrentAmmoCount(ItemStack stack, int count) { magazine = count; }
        @Override public boolean useDummyAmmo(ItemStack stack) { return dummy; }
        @Override public int getDummyAmmoAmount(ItemStack stack) { return dummyReserve; }
        @Override public void addDummyAmmoAmount(ItemStack stack, int count) { dummyReserve += count; }
        @Override public boolean hasAttachmentLock(ItemStack stack) { return locked; }
        @Override public ItemStack getAttachment(ItemStack stack, AttachmentType type) {
            return type == AttachmentType.EXTENDED_MAG ? attachment : ItemStack.EMPTY;
        }
        @Override public void installAttachment(ItemStack stack, ItemStack replacement) { attachment = replacement; }
        @Override public void unloadAttachment(ItemStack stack, AttachmentType type) {
            if (!rejectRemoval) attachment = ItemStack.EMPTY;
        }
        @Override public boolean startBolt(ShooterDataHolder data, ItemStack stack, LivingEntity shooter) { return true; }
        @Override public boolean tickBolt(ShooterDataHolder data, ItemStack stack, LivingEntity shooter) { return false; }
        @Override public void shoot(ShooterDataHolder data, ItemStack stack, Supplier<Float> pitch,
                                    Supplier<Float> yaw, LivingEntity shooter) { }
        @Override public boolean startReload(ShooterDataHolder data, ItemStack stack, LivingEntity shooter) { return true; }
        @Override public ReloadState tickReload(ShooterDataHolder data, ItemStack stack, LivingEntity shooter) { return new ReloadState(); }
        @Override public void interruptReload(ShooterDataHolder data, ItemStack stack, LivingEntity shooter) { }
        @Override public void fireSelect(ShooterDataHolder data, ItemStack stack) { }
        @Override public void melee(ShooterDataHolder data, LivingEntity shooter, ItemStack stack) { }
    }

    private static final class Context implements IPayloadContext {
        final ServerPlayer player;
        final Queue<Runnable> pending = new ArrayDeque<>();
        Context(ServerPlayer player) { this.player = player; }
        @Override public Player player() { return player; }
        @Override public CompletableFuture<Void> enqueueWork(Runnable task) {
            pending.add(task);
            return new CompletableFuture<>();
        }
        void drain() { while (!pending.isEmpty()) pending.remove().run(); }
    }

    private static final class Fixture {
        final ServerPlayer player = new ServerPlayer();
        final Gun gun = new Gun();
        final ItemStack gunStack = new ItemStack(gun);
        final Context context = new Context(player);
        Fixture(AmmoSource oldSource) {
            TimelessAPI.gunAvailable = true;
            TimelessAPI.ammoAvailable = true;
            TimelessAPI.INDEX.data.reload.type = FeedType.MAGAZINE;
            TimelessAPI.INDEX.data.reload.infinite = false;
            TimelessAPI.INDEX.data.max = 3;
            ItemHandlerHelper.given = 0;
            NetworkHandler.sent = 0;
            AttachmentPropertyManager.changes = 0;
            gun.attachment = new ItemStack(new Attachment(oldSource));
            player.inventory.setItem(0, gunStack);
        }
        void refit(AmmoSource newSource) {
            player.inventory.setItem(1, new ItemStack(new Attachment(newSource)));
            // Intentionally spoof SCOPE: the real attachment's EXTENDED_MAG type controls refund.
            ClientMessageRefitGun.handle(new ClientMessageRefitGun(1, 0, AttachmentType.SCOPE), context);
            check(gun.magazine == 8 && context.pending.size() == 1, "refit queues work without early mutation");
            context.drain();
        }
        void unload() {
            ClientMessageUnloadAttachment.handle(new ClientMessageUnloadAttachment(0, AttachmentType.EXTENDED_MAG), context);
            context.drain();
        }
    }

    public static void main(String[] args) {
        AmmoSourceRegistry.register((entity, stack) -> {
            if (!(stack.getItem() instanceof Gun gun)) return null;
            return gun.attachment.getItem() instanceof Attachment attachment ? attachment.source : null;
        });

        Source old = new Source(); old.limit = 3;
        Source replacement = new Source();
        Fixture changed = new Fixture(old);
        ItemStack originalAttachment = changed.gun.attachment;
        changed.refit(replacement);
        check(old.accepted == 3 && old.refundCalls == 1 && replacement.refundCalls == 0
                        && changed.gun.magazine == 5 && ItemHandlerHelper.given == 0,
                "refit refunds the original source only; unaccepted rounds remain loaded");
        check(changed.player.inventory.getItem(1) == originalAttachment && changed.player.inventoryMenu.broadcasts == 1
                        && AttachmentPropertyManager.changes == 1 && NetworkHandler.sent == 1,
                "original attachment, event and synchronization retain their existing behavior");
        check(AmmoSourceRegistry.findCustomAmmoSourceForRefund(changed.player, changed.gunStack).orElseThrow() == replacement,
                "the snapshot is gone after the handler returns");

        AmmoSource legacy = new AmmoSource() {
            @Override public boolean hasAmmo(LivingEntity shooter, ItemStack stack) { return true; }
            @Override public int consumeAmmo(LivingEntity shooter, ItemStack stack, int count) { return count; }
        };
        Fixture refused = new Fixture(legacy);
        ItemStack removed = refused.gun.attachment;
        refused.unload();
        check(refused.gun.magazine == 8 && ItemHandlerHelper.given == 0 && refused.gun.attachment.isEmpty()
                        && refused.player.inventory.getItem(1) == removed && refused.player.inventoryMenu.broadcasts == 1,
                "a legacy source refusing the refund cannot materialize vanilla ammo after attachment removal");

        Source newlyInstalled = new Source();
        Fixture fromInventory = new Fixture(null);
        fromInventory.refit(newlyInstalled);
        check(fromInventory.gun.magazine == 0 && ItemHandlerHelper.given == 8 && newlyInstalled.refundCalls == 0,
                "ammo from ordinary inventory is not redirected to a newly installed custom source");

        Source unlimitedSource = new Source();
        Fixture infinite = new Fixture(unlimitedSource);
        TimelessAPI.INDEX.data.reload.infinite = true;
        infinite.refit(null);
        check(infinite.gun.magazine == 0 && unlimitedSource.refundCalls == 0 && ItemHandlerHelper.given == 0,
                "infinite reload does not create a custom-source refund");

        Source failedSource = new Source();
        Fixture failedRemoval = new Fixture(failedSource);
        failedRemoval.gun.rejectRemoval = true;
        failedRemoval.unload();
        check(!failedRemoval.gun.attachment.isEmpty() && failedRemoval.gun.magazine == 8
                        && failedSource.refundCalls == 0 && ItemHandlerHelper.given == 0
                        && AttachmentPropertyManager.changes == 0 && failedRemoval.player.inventoryMenu.broadcasts == 0,
                "failed removal cannot refund or duplicate the attachment");

        Source creativeSource = new Source();
        Fixture creative = new Fixture(creativeSource);
        creative.player.creative = true;
        creative.refit(null);
        check(creative.gun.magazine == 3 && creativeSource.refundCalls == 0 && ItemHandlerHelper.given == 0,
                "creative magazine resize still fills to the new capacity");

        Source dummySource = new Source();
        Fixture dummy = new Fixture(dummySource);
        dummy.gun.dummy = true;
        dummy.refit(null);
        check(dummy.gun.magazine == 0 && dummy.gun.dummyReserve == 8 && dummySource.refundCalls == 0,
                "dummy ammo retains priority over a registered source");
        Fixture fuel = new Fixture(dummySource);
        fuel.gun.dummy = true; TimelessAPI.INDEX.data.reload.type = FeedType.FUEL;
        fuel.refit(null);
        check(fuel.gun.magazine == 0 && fuel.gun.dummyReserve == 0 && dummySource.refundCalls == 0,
                "fuel reload clears without a refund");
        Fixture directFeed = new Fixture(dummySource);
        TimelessAPI.INDEX.data.reload.type = FeedType.INVENTORY;
        directFeed.refit(null);
        check(directFeed.gun.magazine == 8 && dummySource.refundCalls == 0 && ItemHandlerHelper.given == 0,
                "direct-feed guns preserve the prior no-unload rule");

        Fixture absent = new Fixture(dummySource);
        TimelessAPI.gunAvailable = false;
        absent.refit(null);
        check(absent.gun.magazine == 8 && dummySource.refundCalls == 0 && ItemHandlerHelper.given == 0,
                "missing gun data does not discard or materialize rounds");

        Source clientSource = new Source();
        Fixture client = new Fixture(clientSource);
        client.player.world.client = true;
        client.gun.dropAllAmmo(client.player, client.gunStack);
        check(client.gun.magazine == 8 && clientSource.refundCalls == 0 && ItemHandlerHelper.given == 0,
                "a public client-side call does not settle custom storage");
        System.out.println("Production refit packet, gun and ammo-source settlement tests passed against stubs");
    }
}
