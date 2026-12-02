package com.tacz.guns.network.message;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.item.IAttachment;
import com.tacz.guns.api.item.GunTabType;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import com.tacz.guns.api.item.ammo.AmmoSource;
import com.tacz.guns.api.item.ammo.AmmoSourceRegistry;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.entity.shooter.ShooterDataHolder;
import com.tacz.guns.network.NetworkHandler;
import com.tacz.guns.resource.modifier.AttachmentPropertyManager;
import com.tacz.guns.resource.pojo.data.gun.FeedType;
import com.tacz.guns.util.VirtualOemAttachment;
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
        final AttachmentType type;
        Attachment(AmmoSource source) { this(source, AttachmentType.EXTENDED_MAG); }
        Attachment(AmmoSource source, AttachmentType type) { this.source = source; this.type = type; }
        @Override public AttachmentType getType(ItemStack stack) { return type; }
        @Override public Identifier getAttachmentId(ItemStack stack) { return Identifier.parse("fixture:mag"); }
    }

    private static final class Gun extends AbstractGunItem implements IAttachment {
        int magazine = 8, dummyReserve, reserveLimit = Integer.MAX_VALUE;
        boolean dummy, rejectRemoval, rejectInstall, mutateOld, locked, wrongInstall, throwInstall, throwRemoval, rejectDummy;
        Gun() { super(new Item.Properties()); }
        @Override public Identifier getGunId(ItemStack stack) { return Identifier.parse("fixture:gun"); }
        @Override public AttachmentType getType(ItemStack stack) { return AttachmentType.EXTENDED_MAG; }
        @Override public Identifier getAttachmentId(ItemStack stack) { return Identifier.parse("fixture:hybrid"); }
        @Override public int getCurrentAmmoCount(ItemStack stack) { return magazine; }
        @Override public void setCurrentAmmoCount(ItemStack stack, int count) { magazine = count; }
        @Override public boolean useDummyAmmo(ItemStack stack) { return dummy; }
        @Override public int getDummyAmmoAmount(ItemStack stack) { return dummyReserve; }
        @Override public void addDummyAmmoAmount(ItemStack stack, int count) {
            if (!rejectDummy) dummyReserve = Math.min(reserveLimit, dummyReserve + count);
        }
        @Override public boolean hasMaxDummyAmmo(ItemStack stack) { return reserveLimit != Integer.MAX_VALUE; }
        @Override public int getMaxDummyAmmoAmount(ItemStack stack) { return reserveLimit; }
        @Override public boolean hasAttachmentLock(ItemStack stack) { return locked; }
        @Override public ItemStack getAttachment(ItemStack stack, AttachmentType type) {
            return type == AttachmentType.EXTENDED_MAG && stack.mounted != null ? stack.mounted : ItemStack.EMPTY;
        }
        @Override public void installAttachment(ItemStack stack, ItemStack replacement) {
            if (rejectInstall) return;
            if (mutateOld && stack.mounted != null && !stack.mounted.isEmpty()) stack.mounted.setCount(0);
            stack.mounted = wrongInstall ? replacement.copyWithCount(2) : replacement;
            if (throwInstall) throw new IllegalStateException("setter failed after a component write");
        }
        @Override public void unloadAttachment(ItemStack stack, AttachmentType type) {
            if (!rejectRemoval) {
                if (mutateOld && stack.mounted != null && !stack.mounted.isEmpty()) stack.mounted.setCount(0);
                stack.mounted = ItemStack.EMPTY;
                if (throwRemoval) throw new IllegalStateException("removal failed after a component write");
            }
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
            AttachmentPropertyManager.fail = false;
            gunStack.mounted = new ItemStack(new Attachment(oldSource));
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
            if (!(stack.getItem() instanceof Gun) || stack.mounted == null) return null;
            return stack.mounted.getItem() instanceof Attachment attachment ? attachment.source : null;
        });

        Source old = new Source(); old.limit = 3;
        Source replacement = new Source();
        Fixture changed = new Fixture(old);
        ItemStack originalAttachment = changed.gunStack.mounted;
        changed.refit(replacement);
        check(old.accepted == 3 && old.refundCalls == 1 && replacement.refundCalls == 0
                        && changed.gun.magazine == 5 && ItemHandlerHelper.given == 0,
                "refit refunds the original source only; unaccepted rounds remain loaded");
        check(ItemStack.matches(changed.player.inventory.getItem(1), originalAttachment) && changed.player.inventoryMenu.broadcasts == 1
                        && AttachmentPropertyManager.changes == 1 && NetworkHandler.sent == 1,
                "original attachment, event and synchronization retain their existing behavior");
        check(AmmoSourceRegistry.findCustomAmmoSourceForRefund(changed.player, changed.gunStack).orElseThrow() == replacement,
                "the snapshot is gone after the handler returns");

        AmmoSource legacy = new AmmoSource() {
            @Override public boolean hasAmmo(LivingEntity shooter, ItemStack stack) { return true; }
            @Override public int consumeAmmo(LivingEntity shooter, ItemStack stack, int count) { return count; }
        };
        Fixture refused = new Fixture(legacy);
        ItemStack removed = refused.gunStack.mounted;
        refused.unload();
        check(refused.gun.magazine == 8 && ItemHandlerHelper.given == 0 && refused.gunStack.mounted.isEmpty()
                        && ItemStack.matches(refused.player.inventory.getItem(1), removed) && refused.player.inventoryMenu.broadcasts == 1,
                "a legacy source refusing the refund cannot materialize vanilla ammo after attachment removal");

        Source newlyInstalled = new Source();
        Fixture fromInventory = new Fixture(null);
        fromInventory.refit(newlyInstalled);
        check(fromInventory.gun.magazine == 0 && fromInventory.player.inventory.ammoInserted == 8
                        && newlyInstalled.refundCalls == 0,
                "ammo from ordinary inventory is not redirected to a newly installed custom source");

        Fixture manyRounds = new Fixture(null);
        manyRounds.gun.magazine = 33;
        manyRounds.player.inventory.setItem(1, new ItemStack(new Attachment(null)));
        ClientMessageRefitGun.handle(new ClientMessageRefitGun(1, 0, AttachmentType.EXTENDED_MAG), manyRounds.context);
        manyRounds.context.drain();
        check(manyRounds.player.inventory.ammoInserted == 33 && manyRounds.gun.magazine == 0,
                "ordinary refund preserves boundary counts across multiple stacks");

        Fixture partialRounds = new Fixture(null);
        partialRounds.player.inventory.ammoCapacity = 3;
        partialRounds.player.world.acceptedLimit = 0;
        partialRounds.refit(null);
        check(partialRounds.player.inventory.ammoInserted == 3 && partialRounds.gun.magazine == 5
                        && partialRounds.player.world.spawned.isEmpty(),
                "failed world spawn leaves unreturned ordinary rounds loaded");

        Fixture freeInventoryRounds = new Fixture(null);
        TimelessAPI.INDEX.data.reload.infinite = true;
        freeInventoryRounds.refit(null);
        check(freeInventoryRounds.gun.magazine == 0 && freeInventoryRounds.player.inventory.ammoInserted == 0,
                "infinite inventory reload cannot mint physical ammo during refit");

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
        check(!failedRemoval.gunStack.mounted.isEmpty() && failedRemoval.gun.magazine == 8
                        && failedSource.refundCalls == 0 && ItemHandlerHelper.given == 0
                        && AttachmentPropertyManager.changes == 0 && failedRemoval.player.inventoryMenu.broadcasts == 0,
                "failed removal cannot refund or duplicate the attachment");

        Source failedInstallSource = new Source();
        Fixture failedInstall = new Fixture(failedInstallSource);
        ItemStack stillMounted = failedInstall.gunStack.mounted;
        failedInstall.gun.rejectInstall = true;
        failedInstall.refit(new Source());
        check(failedInstall.gunStack.mounted == stillMounted && !failedInstall.player.inventory.getItem(1).isEmpty()
                        && failedInstall.gun.magazine == 8 && failedInstallSource.refundCalls == 0
                        && AttachmentPropertyManager.changes == 0 && failedInstall.player.inventoryMenu.broadcasts == 0,
                "a no-op addon setter cannot duplicate its still-mounted old attachment");

        Source wrongSource = new Source();
        Fixture wrongInstall = new Fixture(wrongSource);
        ItemStack beforeWrong = wrongInstall.gunStack.copy();
        wrongInstall.gun.wrongInstall = true;
        wrongInstall.refit(new Source());
        check(ItemStack.matches(wrongInstall.player.inventory.getItem(0), beforeWrong)
                        && wrongInstall.player.inventory.getItem(1).getCount() == 1
                        && wrongSource.refundCalls == 0 && AttachmentPropertyManager.changes == 0,
                "an unexpected component write is rolled back without consuming or returning items");

        Source throwingSource = new Source();
        Fixture throwingInstall = new Fixture(throwingSource);
        ItemStack beforeThrow = throwingInstall.gunStack.copy();
        throwingInstall.gun.throwInstall = true;
        throwingInstall.refit(new Source());
        check(ItemStack.matches(throwingInstall.player.inventory.getItem(0), beforeThrow)
                        && throwingInstall.player.inventory.getItem(1).getCount() == 1
                        && throwingSource.refundCalls == 0 && AttachmentPropertyManager.changes == 0,
                "a throwing setter's item-component mutation is rolled back");

        Fixture throwingRemoval = new Fixture(legacy);
        ItemStack beforeRemoval = throwingRemoval.gunStack.copy();
        throwingRemoval.gun.throwRemoval = true;
        throwingRemoval.unload();
        check(ItemStack.matches(throwingRemoval.player.inventory.getItem(0), beforeRemoval)
                        && throwingRemoval.player.inventory.getItem(1).isEmpty() && throwingRemoval.gun.magazine == 8,
                "a throwing removal restores the gun's component snapshot");

        Source stackedSource = new Source();
        Fixture stackedPart = new Fixture(stackedSource);
        ItemStack oldPart = stackedPart.gunStack.mounted.copy();
        stackedPart.player.inventory.setItem(1, new ItemStack(new Attachment(null), 3));
        ClientMessageRefitGun.handle(new ClientMessageRefitGun(1, 0, AttachmentType.SCOPE), stackedPart.context);
        stackedPart.context.drain();
        check(stackedPart.gunStack.mounted.getCount() == 1 && stackedPart.player.inventory.getItem(1).getCount() == 2
                        && ItemStack.matches(stackedPart.player.inventory.getItem(2), oldPart)
                        && stackedSource.accepted == 8,
                "a stackable addon part contributes one item, keeps two and returns the old part separately");

        Fixture fullRefit = new Fixture(null);
        ItemStack fullOld = fullRefit.gunStack.mounted.copy();
        fullRefit.player.inventory.setItem(1, new ItemStack(new Attachment(null), 3));
        for (int i = 2; i < fullRefit.player.inventory.getContainerSize(); i++) {
            fullRefit.player.inventory.setItem(i, new ItemStack(new Item()));
        }
        ClientMessageRefitGun.handle(new ClientMessageRefitGun(1, 0, AttachmentType.SCOPE), fullRefit.context);
        fullRefit.context.drain();
        check(ItemStack.matches(fullRefit.gunStack.mounted, fullOld) && fullRefit.player.inventory.getItem(1).getCount() == 3
                        && fullRefit.gun.magazine == 8 && AttachmentPropertyManager.changes == 0,
                "without a return slot, a stacked replacement leaves both physical parts untouched");
        fullRefit.unload();
        check(ItemStack.matches(fullRefit.gunStack.mounted, fullOld) && fullRefit.gun.magazine == 8
                        && fullRefit.player.dropped == 0, "a full inventory refuses physical removal without loss");

        Fixture stackedGun = new Fixture(null);
        stackedGun.gunStack.setCount(2);
        stackedGun.player.inventory.setItem(1, new ItemStack(new Attachment(null)));
        ItemStack stackedGunBefore = stackedGun.gunStack.copy();
        ClientMessageRefitGun.handle(new ClientMessageRefitGun(1, 0, AttachmentType.EXTENDED_MAG), stackedGun.context);
        stackedGun.context.drain();
        stackedGun.unload();
        check(ItemStack.matches(stackedGun.gunStack, stackedGunBefore) && stackedGun.player.inventory.getItem(1).getCount() == 1
                        && stackedGun.gun.magazine == 8 && AttachmentPropertyManager.changes == 0,
                "stacked guns cannot duplicate a single part across multiple guns");

        Fixture samePart = new Fixture(null);
        samePart.player.inventory.setItem(1, samePart.gunStack.mounted.copyWithCount(3));
        ClientMessageRefitGun.handle(new ClientMessageRefitGun(1, 0, AttachmentType.EXTENDED_MAG), samePart.context);
        samePart.context.drain();
        check(samePart.player.inventory.getItem(1).getCount() == 3 && samePart.gun.magazine == 8
                        && AttachmentPropertyManager.changes == 0,
                "identical mounted and replacement components are an unchanged no-op");

        Source eventSource = new Source();
        Fixture eventFailure = new Fixture(eventSource);
        ItemStack eventOld = eventFailure.gunStack.mounted.copy();
        ItemStack eventNew = new ItemStack(new Attachment(null));
        eventFailure.player.inventory.setItem(1, eventNew);
        AttachmentPropertyManager.fail = true;
        ClientMessageRefitGun.handle(new ClientMessageRefitGun(1, 0, AttachmentType.EXTENDED_MAG), eventFailure.context);
        try {
            eventFailure.context.drain();
            throw new AssertionError("fixture event should throw");
        } catch (IllegalStateException expected) { }
        check(ItemStack.matches(eventFailure.gunStack.mounted, eventNew)
                        && ItemStack.matches(eventFailure.player.inventory.getItem(1), eventOld)
                        && eventSource.accepted == 8 && eventFailure.gun.magazine == 0,
                "ownership and ammo settle before an addon event can abort the handler");

        Fixture hiddenSlot = new Fixture(null);
        ItemStack disallowed = new ItemStack(new Attachment(null, AttachmentType.SCOPE));
        hiddenSlot.player.inventory.setItem(1, disallowed);
        ClientMessageRefitGun.handle(new ClientMessageRefitGun(1, 0, AttachmentType.SCOPE), hiddenSlot.context);
        hiddenSlot.context.drain();
        check(hiddenSlot.player.inventory.getItem(1) == disallowed && hiddenSlot.gun.magazine == 8
                        && AttachmentPropertyManager.changes == 0, "a disallowed real type never reaches the setter");
        hiddenSlot.player.inventory.setItem(1, new ItemStack(new Attachment(null, AttachmentType.NONE)));
        ClientMessageRefitGun.handle(new ClientMessageRefitGun(1, 0, AttachmentType.NONE), hiddenSlot.context);
        hiddenSlot.context.drain();
        check(hiddenSlot.gun.magazine == 8 && AttachmentPropertyManager.changes == 0, "NONE is not a writable slot");
        ClientMessageRefitGun.handle(new ClientMessageRefitGun(0, 0, AttachmentType.EXTENDED_MAG), hiddenSlot.context);
        hiddenSlot.context.drain();
        check(hiddenSlot.player.inventory.getItem(0) == hiddenSlot.gunStack && hiddenSlot.gun.magazine == 8,
                "a hybrid gun/attachment cannot replace its own inventory slot");

        Source virtualSource = new Source();
        Fixture virtualRefit = new Fixture(virtualSource);
        VirtualOemAttachment.mark(virtualRefit.gunStack.mounted);
        check(VirtualOemAttachment.isMarked(virtualRefit.gunStack.mounted), "virtual marker round trip through the fixture");
        virtualRefit.refit(null);
        check(virtualRefit.player.inventory.getItem(1).isEmpty() && !virtualRefit.gunStack.mounted.isEmpty()
                        && !VirtualOemAttachment.isMarked(virtualRefit.gunStack.mounted)
                        && virtualSource.accepted == 8 && virtualRefit.player.dropped == 0,
                "replacing a virtual part consumes the physical replacement without materializing the virtual old part");

        Fixture virtualUnload = new Fixture(legacy);
        VirtualOemAttachment.mark(virtualUnload.gunStack.mounted);
        for (int i = 1; i < virtualUnload.player.inventory.getContainerSize(); i++) {
            virtualUnload.player.inventory.setItem(i, new ItemStack(new Item()));
        }
        virtualUnload.unload();
        check(virtualUnload.gunStack.mounted.isEmpty() && virtualUnload.player.dropped == 0
                        && virtualUnload.player.inventoryMenu.broadcasts == 1,
                "virtual removal does not materialize an item even with a full inventory");

        Fixture virtualFullRefit = new Fixture(legacy);
        VirtualOemAttachment.mark(virtualFullRefit.gunStack.mounted);
        virtualFullRefit.player.inventory.setItem(1, new ItemStack(new Attachment(null), 3));
        for (int i = 2; i < virtualFullRefit.player.inventory.getContainerSize(); i++) {
            virtualFullRefit.player.inventory.setItem(i, new ItemStack(new Item()));
        }
        ClientMessageRefitGun.handle(new ClientMessageRefitGun(1, 0, AttachmentType.SCOPE), virtualFullRefit.context);
        virtualFullRefit.context.drain();
        check(virtualFullRefit.player.inventory.getItem(1).getCount() == 2
                        && virtualFullRefit.gunStack.mounted.getCount() == 1
                        && !VirtualOemAttachment.isMarked(virtualFullRefit.gunStack.mounted),
                "a virtual old part needs no return slot when replacing from a stack");

        Fixture liveCopy = new Fixture(legacy);
        liveCopy.gun.mutateOld = true;
        liveCopy.unload();
        check(liveCopy.gunStack.mounted.isEmpty() && liveCopy.player.inventory.getItem(1).getCount() == 1,
                "a live addon attachment reference is snapshotted before removal");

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
        Fixture limitedDummy = new Fixture(dummySource);
        limitedDummy.gun.dummy = true; limitedDummy.gun.dummyReserve = 98; limitedDummy.gun.reserveLimit = 100;
        limitedDummy.refit(null);
        check(limitedDummy.gun.dummyReserve == 100 && limitedDummy.gun.magazine == 6,
                "dummy reserve capacity settles only the accepted rounds");
        Fixture rejectedDummy = new Fixture(dummySource);
        rejectedDummy.gun.dummy = true; rejectedDummy.gun.rejectDummy = true;
        rejectedDummy.refit(null);
        check(rejectedDummy.gun.dummyReserve == 0 && rejectedDummy.gun.magazine == 8,
                "an addon reserve refusing its offered rounds cannot erase the magazine");
        Fixture overflowDummy = new Fixture(dummySource);
        overflowDummy.gun.dummy = true; overflowDummy.gun.dummyReserve = Integer.MAX_VALUE - 2;
        overflowDummy.refit(null);
        check(overflowDummy.gun.dummyReserve == Integer.MAX_VALUE && overflowDummy.gun.magazine == 6,
                "dummy reserve settlement cannot overflow integer bounds");
        Fixture freeDummy = new Fixture(dummySource);
        freeDummy.gun.dummy = true; freeDummy.gun.dummyReserve = 5;
        TimelessAPI.INDEX.data.reload.infinite = true;
        freeDummy.refit(null);
        check(freeDummy.gun.magazine == 0 && freeDummy.gun.dummyReserve == 5,
                "infinite reload cannot credit free rounds to dummy reserve");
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
        TimelessAPI.listEnabled = true;
        GunItemBuilder.defaultRequests = 0;
        check(AbstractGunItem.fillItemCategory(GunTabType.RIFLE).size() == 1 && GunItemBuilder.defaultRequests == 1,
                "the production creative-tab gun entry opts in to pack defaults");
        TimelessAPI.listEnabled = false;
        System.out.println("Production refit packet, gun and ammo-source settlement tests passed against stubs");
    }
}
