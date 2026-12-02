package com.tacz.guns.network.message;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.ReloadState;
import com.tacz.guns.api.item.IAttachment;
import com.tacz.guns.api.item.GunTabType;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import com.tacz.guns.api.item.builder.AttachmentItemBuilder;
import com.tacz.guns.api.item.ammo.AmmoSource;
import com.tacz.guns.api.item.ammo.AmmoSourceRegistry;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.client.gui.components.refit.RefitAttachmentOptions;
import com.tacz.guns.entity.shooter.ShooterDataHolder;
import com.tacz.guns.network.NetworkHandler;
import com.tacz.guns.resource.modifier.AttachmentPropertyManager;
import com.tacz.guns.resource.pojo.data.gun.FeedType;
import com.tacz.guns.resource.pojo.data.gun.BuiltInAttachment;
import com.tacz.guns.util.VirtualOemAttachment;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayDeque;
import java.util.List;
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
        boolean stripMarker, wrongGunCount, denyCheck, mutateCheck, mutatePartCheck, throwCheck;
        AttachmentType mountType = AttachmentType.EXTENDED_MAG, hybridType = AttachmentType.EXTENDED_MAG;
        Runnable installHook = () -> { };
        Gun() { super(new Item.Properties()); }
        @Override public Identifier getGunId(ItemStack stack) { return Identifier.parse("fixture:gun"); }
        @Override public AttachmentType getType(ItemStack stack) { return hybridType; }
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
        @Override public boolean allowAttachment(ItemStack stack, ItemStack part) {
            if (mutateCheck) stack.ammoCount = 42;
            if (mutatePartCheck) { part.virtualOem = false; part.setCount(5); }
            if (throwCheck) throw new IllegalStateException("predicate failed");
            return !denyCheck && super.allowAttachment(stack, part);
        }
        @Override public ItemStack getAttachment(ItemStack stack, AttachmentType type) {
            return type == mountType && stack.mounted != null ? stack.mounted : ItemStack.EMPTY;
        }
        @Override public void installAttachment(ItemStack stack, ItemStack replacement) {
            if (rejectInstall) return;
            if (mutateOld && stack.mounted != null && !stack.mounted.isEmpty()) stack.mounted.setCount(0);
            if (stripMarker) replacement.virtualOem = false;
            stack.mounted = wrongInstall ? replacement.copyWithCount(2) : replacement;
            if (wrongGunCount) stack.setCount(2);
            installHook.run();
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
            TimelessAPI.INDEX.data.options.clear();
            TimelessAPI.INDEX.data.allowed.clear();
            TimelessAPI.INDEX.data.allowed.add(AttachmentType.EXTENDED_MAG);
            AttachmentItemBuilder.PART_TYPES.clear();
            AttachmentItemBuilder.PART_SORTS.clear();
            AttachmentItemBuilder.substitute = null;
            AttachmentItemBuilder.count = 1;
            net.minecraft.world.entity.player.Inventory.handedToPlayer = 0;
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

    private static final Identifier GUN_ID = Identifier.parse("fixture:gun");
    private static final Identifier OEM_ID = Identifier.parse("fixture:virtual_mag");
    private static final Identifier OTHER_ID = Identifier.parse("fixture:other");

    private static Fixture virtualFixture(AmmoSource source, AttachmentType type) {
        Fixture fixture = new Fixture(source);
        fixture.gun.mountType = type;
        if (!TimelessAPI.INDEX.data.allowed.contains(type)) TimelessAPI.INDEX.data.allowed.add(type);
        TimelessAPI.INDEX.data.options.put(type, new BuiltInAttachment(List.of(OEM_ID), null, null, true));
        AttachmentItemBuilder.PART_TYPES.put(OEM_ID, type);
        return fixture;
    }

    private static void request(Fixture fixture, int slot, Identifier gun, AttachmentType type, Identifier part) {
        ClientMessageInstallVirtualAttachment.handle(new ClientMessageInstallVirtualAttachment(slot, gun, type, part), fixture.context);
        fixture.context.drain();
    }

    private static void refusedVirtual(Fixture fixture, ItemStack before, String reason) {
        check(ItemStack.matches(fixture.player.inventory.getItem(0), before) && fixture.gun.magazine == 8
                        && AttachmentPropertyManager.changes == 0 && fixture.player.inventoryMenu.broadcasts == 0
                        && NetworkHandler.sent == 0 && fixture.player.dropped == 0, reason);
    }

    private static void virtualRequests() {
        Source oldSource = new Source();
        Fixture success = virtualFixture(oldSource, AttachmentType.EXTENDED_MAG);
        ItemStack physicalOld = success.gunStack.mounted.copy();
        ClientMessageInstallVirtualAttachment.handle(new ClientMessageInstallVirtualAttachment(
                0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID), success.context);
        check(success.context.pending.size() == 1 && ItemStack.matches(success.gunStack.mounted, physicalOld),
                "virtual packet must enqueue without modifying the inventory");
        success.context.drain();
        ItemStack installed = success.gunStack.mounted;
        check(installed.getCount() == 1 && VirtualOemAttachment.isMarked(installed)
                        && OEM_ID.equals(IAttachment.getIAttachmentOrNull(installed).getAttachmentId(installed))
                        && ItemStack.matches(success.player.inventory.getItem(1), physicalOld)
                        && oldSource.accepted == 8 && success.gun.magazine == 0
                        && AttachmentPropertyManager.changes == 1 && success.player.inventoryMenu.broadcasts == 1
                        && NetworkHandler.sent == 1 && success.player.dropped == 0,
                "selecting a declared option returns the old physical part and refunds the original source");

        Fixture full = virtualFixture(null, AttachmentType.EXTENDED_MAG);
        ItemStack fullBefore = full.gunStack.copy();
        for (int i = 1; i < full.player.inventory.getContainerSize(); i++) full.player.inventory.setItem(i, new ItemStack(new Item()));
        request(full, 0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        refusedVirtual(full, fullBefore, "full inventory refuses a physical return without mutation");

        Source fullVirtualSource = new Source();
        Fixture fullVirtual = virtualFixture(fullVirtualSource, AttachmentType.EXTENDED_MAG);
        VirtualOemAttachment.mark(fullVirtual.gunStack.mounted);
        for (int i = 1; i < fullVirtual.player.inventory.getContainerSize(); i++) fullVirtual.player.inventory.setItem(i, new ItemStack(new Item()));
        request(fullVirtual, 0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        check(VirtualOemAttachment.isMarked(fullVirtual.gunStack.mounted) && fullVirtualSource.accepted == 8
                        && fullVirtual.player.dropped == 0 && AttachmentPropertyManager.changes == 1,
                "replacing a virtual part works with full inventory and never materializes it");

        Fixture same = virtualFixture(null, AttachmentType.EXTENDED_MAG);
        same.gunStack.mounted = AttachmentItemBuilder.create().setId(OEM_ID).build();
        VirtualOemAttachment.mark(same.gunStack.mounted);
        ItemStack sameBefore = same.gunStack.copy();
        request(same, 0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        refusedVirtual(same, sameBefore, "reselecting the identical virtual part is a no-op");

        Fixture physicalSameId = virtualFixture(null, AttachmentType.EXTENDED_MAG);
        physicalSameId.gunStack.mounted = AttachmentItemBuilder.create().setId(OEM_ID).build();
        ItemStack physicalSameOld = physicalSameId.gunStack.mounted.copy();
        request(physicalSameId, 0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        check(ItemStack.matches(physicalSameId.player.inventory.getItem(1), physicalSameOld)
                        && VirtualOemAttachment.isMarked(physicalSameId.gunStack.mounted),
                "a physical part of the same ID remains owned when changing to a virtual option");

        Fixture invalid = virtualFixture(null, AttachmentType.EXTENDED_MAG);
        ItemStack invalidBefore = invalid.gunStack.copy();
        request(invalid, 0, GUN_ID, AttachmentType.EXTENDED_MAG, OTHER_ID);
        request(invalid, 0, OTHER_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        request(invalid, -1, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        request(invalid, 9, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        request(invalid, 0, GUN_ID, AttachmentType.NONE, OEM_ID);
        request(invalid, 0, GUN_ID, null, OEM_ID);
        request(invalid, 0, null, AttachmentType.EXTENDED_MAG, OEM_ID);
        request(invalid, 0, GUN_ID, AttachmentType.EXTENDED_MAG, null);
        invalid.player.spectator = true;
        request(invalid, 0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        invalid.player.spectator = false; invalid.player.alive = false;
        request(invalid, 0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        invalid.player.alive = true; invalid.player.inventory.selected = 1;
        request(invalid, 0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        invalid.player.inventory.selected = 0; invalid.gun.locked = true;
        request(invalid, 0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        invalid.gun.locked = false; invalid.gun.denyCheck = true;
        request(invalid, 0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        invalid.gun.denyCheck = false; TimelessAPI.INDEX.data.allowed.clear();
        request(invalid, 0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        TimelessAPI.INDEX.data.allowed.add(AttachmentType.EXTENDED_MAG);
        TimelessAPI.gunAvailable = false;
        request(invalid, 0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        TimelessAPI.gunAvailable = true;
        refusedVirtual(invalid, invalidBefore, "forged IDs, slots, states, rules and absent indexes are rejected");

        Fixture hidden = virtualFixture(null, AttachmentType.EXTENDED_MAG);
        ItemStack hiddenBefore = hidden.gunStack.copy();
        TimelessAPI.INDEX.data.options.put(AttachmentType.EXTENDED_MAG,
                new BuiltInAttachment(List.of(OEM_ID), OEM_ID, null, false));
        request(hidden, 0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        TimelessAPI.INDEX.data.options.put(AttachmentType.EXTENDED_MAG,
                new BuiltInAttachment(List.of(OEM_ID), null, OEM_ID, true));
        request(hidden, 0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        refusedVirtual(hidden, hiddenBefore, "hidden defaults and legacy display fallback are not selectable");

        Fixture wrongPart = virtualFixture(null, AttachmentType.EXTENDED_MAG);
        ItemStack wrongPartBefore = wrongPart.gunStack.copy();
        AttachmentItemBuilder.PART_TYPES.clear();
        request(wrongPart, 0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        AttachmentItemBuilder.PART_TYPES.put(OEM_ID, AttachmentType.SCOPE);
        request(wrongPart, 0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        AttachmentItemBuilder.PART_TYPES.put(OEM_ID, AttachmentType.EXTENDED_MAG);
        AttachmentItemBuilder.PART_TYPES.put(OTHER_ID, AttachmentType.EXTENDED_MAG);
        AttachmentItemBuilder.substitute = OTHER_ID;
        request(wrongPart, 0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        AttachmentItemBuilder.substitute = null; AttachmentItemBuilder.count = 2;
        request(wrongPart, 0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        refusedVirtual(wrongPart, wrongPartBefore, "missing/wrong part type, substituted ID and stacked factory output are rejected");

        Fixture stacked = virtualFixture(null, AttachmentType.EXTENDED_MAG);
        stacked.gunStack.setCount(2);
        ItemStack stackedBefore = stacked.gunStack.copy();
        request(stacked, 0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        refusedVirtual(stacked, stackedBefore, "a stack of guns cannot multiply one virtual selection");

        Fixture predicates = virtualFixture(null, AttachmentType.EXTENDED_MAG);
        ItemStack predicateBefore = predicates.gunStack.copy();
        predicates.gun.mutateCheck = true;
        request(predicates, 0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        predicates.gun.throwCheck = true;
        request(predicates, 0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        refusedVirtual(predicates, predicateBefore, "mutating and throwing predicates never contaminate the live gun");
        predicates.gun.mutateCheck = false; predicates.gun.throwCheck = false; predicates.gun.mutatePartCheck = true;
        request(predicates, 0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        check(VirtualOemAttachment.isMarked(predicates.gunStack.mounted) && predicates.gunStack.mounted.getCount() == 1,
                "an addon predicate can mutate only its copy of the selected part");

        for (int mode = 0; mode < 5; mode++) {
            Fixture rollback = virtualFixture(null, AttachmentType.EXTENDED_MAG);
            ItemStack rollbackBefore = rollback.gunStack.copy();
            rollback.gun.mutateOld = true;
            switch (mode) {
                case 0 -> rollback.gun.rejectInstall = true;
                case 1 -> rollback.gun.wrongInstall = true;
                case 2 -> rollback.gun.stripMarker = true;
                case 3 -> rollback.gun.wrongGunCount = true;
                case 4 -> rollback.gun.throwInstall = true;
            }
            request(rollback, 0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
            refusedVirtual(rollback, rollbackBefore, "unverified or throwing setter rolls back without ownership or ammo settlement, mode " + mode);
        }

        Fixture reserved = virtualFixture(null, AttachmentType.EXTENDED_MAG);
        ItemStack reservedBefore = reserved.gunStack.copy();
        ItemStack blocker = new ItemStack(new Item());
        reserved.gun.installHook = () -> reserved.player.inventory.setItem(1, blocker);
        request(reserved, 0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        refusedVirtual(reserved, reservedBefore, "a return slot occupied by an addon causes rollback");
        check(reserved.player.inventory.getItem(1) == blocker, "rollback never overwrites the addon's slot");

        Fixture displaced = virtualFixture(null, AttachmentType.EXTENDED_MAG);
        ItemStack replacement = new ItemStack(new Item());
        displaced.gun.installHook = () -> displaced.player.inventory.setItem(0, replacement);
        request(displaced, 0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        check(displaced.player.inventory.getItem(0) == replacement && displaced.player.inventory.getItem(1).isEmpty()
                        && AttachmentPropertyManager.changes == 0 && displaced.gun.magazine == 8,
                "best-effort rollback does not overwrite an independently replaced gun slot");

        Source otherSource = new Source();
        Fixture scope = virtualFixture(otherSource, AttachmentType.SCOPE);
        scope.gunStack.mounted = new ItemStack(new Attachment(otherSource, AttachmentType.SCOPE));
        request(scope, 0, GUN_ID, AttachmentType.SCOPE, OEM_ID);
        check(VirtualOemAttachment.isMarked(scope.gunStack.mounted) && scope.gun.magazine == 8
                        && otherSource.refundCalls == 0 && AttachmentPropertyManager.changes == 1,
                "a non-magazine choice never invokes ammunition settlement");

        Source eventSource = new Source();
        Fixture event = virtualFixture(eventSource, AttachmentType.EXTENDED_MAG);
        ItemStack eventOld = event.gunStack.mounted.copy();
        AttachmentPropertyManager.fail = true;
        ClientMessageInstallVirtualAttachment.handle(new ClientMessageInstallVirtualAttachment(
                0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID), event.context);
        try {
            event.context.drain();
            throw new AssertionError("fixture event should throw");
        } catch (IllegalStateException expected) { }
        check(VirtualOemAttachment.isMarked(event.gunStack.mounted)
                        && ItemStack.matches(event.player.inventory.getItem(1), eventOld)
                        && eventSource.accepted == 8 && event.gun.magazine == 0,
                "physical ownership and original ammo settle before an addon event can throw");

        Fixture providerMutation = virtualFixture(null, AttachmentType.EXTENDED_MAG);
        ItemStack providerBefore = providerMutation.gunStack.copy();
        ItemStack providerBlocker = new ItemStack(new Item());
        AmmoSourceRegistry.register((entity, stack) -> {
            if (entity != providerMutation.player) return null;
            providerMutation.player.inventory.setItem(1, providerBlocker);
            return new Source();
        });
        request(providerMutation, 0, GUN_ID, AttachmentType.EXTENDED_MAG, OEM_ID);
        refusedVirtual(providerMutation, providerBefore, "refund-provider side effects are rechecked before installation");
        check(providerMutation.player.inventory.getItem(1) == providerBlocker, "provider-owned inventory changes are not overwritten");
    }

    private static void virtualChoiceModel() {
        Fixture choices = virtualFixture(null, AttachmentType.EXTENDED_MAG);
        choices.gun.hybridType = AttachmentType.NONE;
        Identifier second = Identifier.parse("fixture:second");
        Identifier display = Identifier.parse("fixture:display");
        Identifier missing = Identifier.parse("fixture:missing");
        Identifier wrongType = Identifier.parse("fixture:wrong_type");
        TimelessAPI.INDEX.data.options.put(AttachmentType.EXTENDED_MAG,
                new BuiltInAttachment(List.of(OEM_ID, second, OEM_ID, display, missing, wrongType), null, display, true));
        AttachmentItemBuilder.PART_TYPES.put(second, AttachmentType.EXTENDED_MAG);
        AttachmentItemBuilder.PART_TYPES.put(display, AttachmentType.EXTENDED_MAG);
        AttachmentItemBuilder.PART_TYPES.put(wrongType, AttachmentType.SCOPE);
        AttachmentItemBuilder.PART_SORTS.put(OEM_ID, 10);
        AttachmentItemBuilder.PART_SORTS.put(second, 1);
        choices.player.inventory.setItem(1, AttachmentItemBuilder.create().setId(OEM_ID).build());
        choices.player.inventory.setItem(2, new ItemStack(new Attachment(null)));

        var oldPeer = RefitAttachmentOptions.collect(choices.player.inventory, choices.gunStack, AttachmentType.EXTENDED_MAG, false);
        check(oldPeer.size() == 2 && oldPeer.stream().noneMatch(RefitAttachmentOptions.Entry::isVirtual)
                        && oldPeer.get(0).slot() == 1 && oldPeer.get(1).slot() == 2,
                "without the optional channel the old physical inventory list is retained");
        var list = RefitAttachmentOptions.collect(choices.player.inventory, choices.gunStack, AttachmentType.EXTENDED_MAG, true);
        // fixture:scope is already carried as a real stack: it stays available through the
        // physical refit payload and is not duplicated as a free choice.
        check(list.size() == 3 && second.equals(list.get(0).virtualId())
                        && list.stream().noneMatch(e -> OEM_ID.equals(e.virtualId()))
                        && VirtualOemAttachment.isMarked(list.get(0).stack())
                        && list.get(1).slot() == 1 && list.get(2).slot() == 2,
                "visible choices are sorted, deduplicated and distinguished from owned same-ID items");
        choices.gunStack.mounted = AttachmentItemBuilder.create().setId(OEM_ID).build();
        VirtualOemAttachment.mark(choices.gunStack.mounted);
        check(RefitAttachmentOptions.collect(choices.player.inventory, choices.gunStack, AttachmentType.EXTENDED_MAG, true).size() == 3,
                "an already installed virtual ID is not offered again, while physical stacks remain");
        choices.gunStack.mounted = AttachmentItemBuilder.create().setId(display).build();
        VirtualOemAttachment.mark(choices.gunStack.mounted);
        check(RefitAttachmentOptions.collect(choices.player.inventory, choices.gunStack, AttachmentType.EXTENDED_MAG, true)
                        .stream().noneMatch(e -> display.equals(e.virtualId())),
                "the mounted fallback preview is not duplicated as a choice");
        TimelessAPI.INDEX.data.options.put(AttachmentType.EXTENDED_MAG,
                new BuiltInAttachment(List.of(OEM_ID), OEM_ID, null, false));
        check(RefitAttachmentOptions.collect(choices.player.inventory, choices.gunStack, AttachmentType.EXTENDED_MAG, true).size() == 2,
                "hidden defaults are omitted from the choice list");
        TimelessAPI.INDEX.data.options.put(AttachmentType.EXTENDED_MAG,
                new BuiltInAttachment(List.of(OEM_ID), null, OEM_ID, false));
        check(!VirtualOemAttachment.shouldShowIcon(GUN_ID, OEM_ID, AttachmentType.EXTENDED_MAG),
                "legacy display-only strings cannot be selected");
        check(RefitAttachmentOptions.collect(choices.player.inventory, choices.gunStack, AttachmentType.NONE, true).isEmpty(),
                "overview has no attachment entries");

        Fixture gate = virtualFixture(null, AttachmentType.EXTENDED_MAG);
        check(RefitAttachmentOptions.canSend(gate.player.inventory, 0, GUN_ID, AttachmentType.EXTENDED_MAG)
                        && !RefitAttachmentOptions.blockedByFullInventory(gate.player.inventory, 0, AttachmentType.EXTENDED_MAG),
                "an empty slot lets the client offer the request");
        check(!RefitAttachmentOptions.canSend(gate.player.inventory, 1, GUN_ID, AttachmentType.EXTENDED_MAG)
                        && !RefitAttachmentOptions.canSend(gate.player.inventory, 0, OTHER_ID, AttachmentType.EXTENDED_MAG)
                        && !RefitAttachmentOptions.canSend(gate.player.inventory, 0, GUN_ID, AttachmentType.NONE),
                "a stale slot, foreign gun ID or NONE type cannot send");
        gate.gunStack.setCount(2);
        check(!RefitAttachmentOptions.canSend(gate.player.inventory, 0, GUN_ID, AttachmentType.EXTENDED_MAG),
                "stacked guns keep the existing single-item rule");
        gate.gunStack.setCount(1);
        Fixture gateFull = virtualFixture(null, AttachmentType.EXTENDED_MAG);
        for (int i = 1; i < gateFull.player.inventory.getContainerSize(); i++) {
            gateFull.player.inventory.setItem(i, new ItemStack(new Item()));
        }
        check(!RefitAttachmentOptions.canSend(gateFull.player.inventory, 0, GUN_ID, AttachmentType.EXTENDED_MAG)
                        && RefitAttachmentOptions.blockedByFullInventory(gateFull.player.inventory, 0, AttachmentType.EXTENDED_MAG),
                "a physical old part with no free slot blocks the client request locally");
        gateFull.gunStack.mounted = AttachmentItemBuilder.create().setId(OEM_ID).build();
        VirtualOemAttachment.mark(gateFull.gunStack.mounted);
        check(RefitAttachmentOptions.canSend(gateFull.player.inventory, 0, GUN_ID, AttachmentType.EXTENDED_MAG)
                        && !RefitAttachmentOptions.blockedByFullInventory(gateFull.player.inventory, 0, AttachmentType.EXTENDED_MAG),
                "a virtual old part never requires an inventory slot");

        Fixture changed = virtualFixture(null, AttachmentType.EXTENDED_MAG);
        changed.gun.hybridType = AttachmentType.NONE;
        changed.gun.mutateCheck = true;
        ItemStack before = changed.gunStack.copy();
        check(RefitAttachmentOptions.collect(changed.player.inventory, changed.gunStack, AttachmentType.EXTENDED_MAG, true).isEmpty()
                        && ItemStack.matches(before, changed.gunStack),
                "a mutating virtual-choice predicate cannot affect the live client gun");
        changed.gun.mutateCheck = false; AttachmentItemBuilder.substitute = OTHER_ID;
        AttachmentItemBuilder.PART_TYPES.put(OTHER_ID, AttachmentType.EXTENDED_MAG);
        check(RefitAttachmentOptions.collect(changed.player.inventory, changed.gunStack, AttachmentType.EXTENDED_MAG, true).isEmpty(),
                "a preview factory substituting a different ID is omitted");
        AttachmentItemBuilder.substitute = null;
        changed.gun.locked = true;
        check(RefitAttachmentOptions.collect(changed.player.inventory, changed.gunStack, AttachmentType.EXTENDED_MAG, true).isEmpty(),
                "a locked gun offers no virtual choices");

        var twenty = java.util.Collections.nCopies(20, new RefitAttachmentOptions.Entry(1, ItemStack.EMPTY, null));
        var last = RefitAttachmentOptions.page(twenty, 99, 8);
        check(last.index() == 2 && last.last() == 2 && last.entries().size() == 4,
                "pagination clamps after the underlying list shrinks");
        var empty = RefitAttachmentOptions.page(List.of(), -5, 8);
        check(empty.index() == 0 && empty.last() == 0 && empty.entries().isEmpty(),
                "empty lists and negative page requests are safe");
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
                        && changed.gun.magazine == 5 && net.minecraft.world.entity.player.Inventory.handedToPlayer == 0,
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
        check(refused.gun.magazine == 8 && net.minecraft.world.entity.player.Inventory.handedToPlayer == 0 && refused.gunStack.mounted.isEmpty()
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
        check(infinite.gun.magazine == 0 && unlimitedSource.refundCalls == 0 && net.minecraft.world.entity.player.Inventory.handedToPlayer == 0,
                "infinite reload does not create a custom-source refund");

        Source failedSource = new Source();
        Fixture failedRemoval = new Fixture(failedSource);
        failedRemoval.gun.rejectRemoval = true;
        failedRemoval.unload();
        check(!failedRemoval.gunStack.mounted.isEmpty() && failedRemoval.gun.magazine == 8
                        && failedSource.refundCalls == 0 && net.minecraft.world.entity.player.Inventory.handedToPlayer == 0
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
        check(creative.gun.magazine == 3 && creativeSource.refundCalls == 0 && net.minecraft.world.entity.player.Inventory.handedToPlayer == 0,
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
        check(directFeed.gun.magazine == 8 && dummySource.refundCalls == 0 && net.minecraft.world.entity.player.Inventory.handedToPlayer == 0,
                "direct-feed guns preserve the prior no-unload rule");

        Fixture absent = new Fixture(dummySource);
        TimelessAPI.gunAvailable = false;
        absent.refit(null);
        check(absent.gun.magazine == 8 && dummySource.refundCalls == 0 && net.minecraft.world.entity.player.Inventory.handedToPlayer == 0,
                "missing gun data does not discard or materialize rounds");

        Source clientSource = new Source();
        Fixture client = new Fixture(clientSource);
        client.player.world.client = true;
        client.gun.dropAllAmmo(client.player, client.gunStack);
        check(client.gun.magazine == 8 && clientSource.refundCalls == 0 && net.minecraft.world.entity.player.Inventory.handedToPlayer == 0,
                "a public client-side call does not settle custom storage");
        TimelessAPI.listEnabled = true;
        GunItemBuilder.defaultRequests = 0;
        check(AbstractGunItem.fillItemCategory(GunTabType.RIFLE).size() == 1 && GunItemBuilder.defaultRequests == 1,
                "the production creative-tab gun entry opts in to pack defaults");
        TimelessAPI.listEnabled = false;
        virtualRequests();
        virtualChoiceModel();
        System.out.println("Production physical/virtual refit packets, choice model, gun and ammo-source settlement tests passed against stubs");
    }
}
