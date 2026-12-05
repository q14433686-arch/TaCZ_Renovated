package com.tacz.guns.util;

import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Runs the actual helper with fake players/inventory/events and upstream transaction sources. */
class AttachmentContractTest {
    private static ItemStack changed(ItemStack live) {
        var candidate = live.copy();
        candidate.set(DataComponents.CUSTOM_NAME, Component.literal("changed"));
        return candidate;
    }

    @Test void stagedSuccessfulInstallDoesNotMutateInputGunOrPart() {
        var key = new DataComponentType<ItemStack>();
        IGun gun = new IGun() {
            public void installAttachment(ItemStack stack, ItemStack part) { stack.set(key, part.copy()); }
            public void unloadAttachment(ItemStack stack, AttachmentType type) { stack.remove(key); }
            public ItemStack getAttachment(ItemStack stack, AttachmentType type) {
                var installed = stack.get(key);
                return installed == null ? ItemStack.EMPTY : installed;
            }
        };
        var live = new ItemStack(Items.STONE);
        var part = new ItemStack(Items.DIRT, 3);
        var candidate = GunAttachmentChange.stageInstall(gun, live, part, AttachmentType.SCOPE);
        assertNotNull(candidate);
        assertNull(live.get(key));
        assertEquals(3, candidate.get(key).getCount());
        assertEquals(3, part.getCount());
    }

    @Test void tossCancellationRejectsReturnAndRestoresGun() {
        var inv = new AmmoConservationContractTest.Slots(1);
        var live = new ItemStack(Items.STONE);
        inv.slots[0] = live;
        var before = live.copy();
        var level = new ServerLevel();
        var player = new ServerPlayer(level, inv);
        var previousCapture = new java.util.ArrayList<net.minecraft.world.entity.item.ItemEntity>();
        player.captureDrops(previousCapture);
        NeoForge.EVENT_BUS.cancel = true;
        try {
            assertFalse(GunAttachmentChange.applyAndReturn(player, live, before, changed(live), new ItemStack(Items.DIRT)));
            assertTrue(ItemStack.matches(before, live));
            assertSame(live, inv.slots[0]);
            assertTrue(level.drops.isEmpty());
            assertSame(previousCapture, player.captureDrops(null));
            assertTrue(previousCapture.isEmpty());
        } finally {
            NeoForge.EVENT_BUS.cancel = false;
        }
    }

    @Test void rejectedEntityRestoresGunAndSuccessfulEntityTransfersWholeStack() {
        for (boolean accepted : new boolean[]{false, true}) {
            var inv = new AmmoConservationContractTest.Slots(1);
            var live = new ItemStack(Items.STONE);
            inv.slots[0] = live;
            var before = live.copy();
            var level = new ServerLevel();
            level.accept = accepted;
            var player = new ServerPlayer(level, inv);
            var previousCapture = new java.util.ArrayList<net.minecraft.world.entity.item.ItemEntity>();
            player.captureDrops(previousCapture);
            assertEquals(accepted, GunAttachmentChange.applyAndReturn(player, live, before, changed(live), new ItemStack(Items.DIRT, 2)));
            assertEquals(accepted ? 1 : 0, level.drops.size());
            assertSame(previousCapture, player.captureDrops(null));
            assertTrue(previousCapture.isEmpty());
            assertEquals(accepted ? Component.literal("changed") : null, live.get(DataComponents.CUSTOM_NAME));
            if (accepted) assertEquals(2, level.drops.getFirst().stack.getCount());
        }
    }

    @Test void occupiedOffhandStacksBeforeEmptyMainSlotAndArmorIsIgnored() {
        var inv = new AmmoConservationContractTest.Slots(41);
        var live = new ItemStack(Items.STONE);
        inv.slots[0] = live;
        inv.slots[36] = new ItemStack(Items.DIRT, 60);
        inv.slots[40] = new ItemStack(Items.DIRT, 63);
        var before = live.copy();
        assertTrue(GunAttachmentChange.applyAndReturn(live, before, changed(live), new ItemStack(Items.DIRT, 2),
                inv, 0, stack -> fail("the inventory fits")));
        assertEquals(60, inv.slots[36].getCount());
        assertEquals(64, inv.slots[40].getCount());
        assertEquals(1, inv.slots[1].getCount());
        assertSame(live, inv.slots[0]);
    }

    @Test void emptyOffhandAndArmorAreNotUsedAsOverflowSlots() {
        var inv = new AmmoConservationContractTest.Slots(41);
        for (int i = 0; i < 36; i++) inv.slots[i] = new ItemStack(Items.STONE, 64);
        var live = new ItemStack(Items.STONE);
        inv.slots[0] = live;
        inv.slots[36] = new ItemStack(Items.DIRT, 60);
        var before = live.copy();
        assertFalse(GunAttachmentChange.applyAndReturn(live, before, changed(live), new ItemStack(Items.DIRT),
                inv, 0, stack -> false));
        assertEquals(60, inv.slots[36].getCount());
        assertTrue(inv.slots[40].isEmpty());
        assertSame(live, inv.slots[0]);
        assertTrue(ItemStack.matches(before, live));
    }

    @Test void exceptionDuringInsertionRollsBackSlotWithoutTouchingGun() {
        var inv = new AmmoConservationContractTest.Slots(2) {
            @Override public int insert(int index, ItemResource resource, int count, TransactionContext tx) {
                int inserted = super.insert(index, resource, count, tx);
                if (inserted > 0) throw new IllegalStateException("handler rejected after writing");
                return inserted;
            }
        };
        var live = new ItemStack(Items.STONE);
        inv.slots[0] = live;
        var before = live.copy();
        assertThrows(IllegalStateException.class, () -> GunAttachmentChange.applyAndReturn(live, before, changed(live),
                new ItemStack(Items.DIRT), inv, 0, stack -> fail("no toss")));
        assertTrue(inv.slots[1].isEmpty());
        assertTrue(ItemStack.matches(before, live));
        assertSame(live, inv.slots[0]);
        assertEquals(Transaction.Lifecycle.NONE, Transaction.getLifecycle());
    }

    @Test void commitCallbackExceptionOccursAfterTransactionAndCannotBeTreatedAsRollback() {
        var inv = new AmmoConservationContractTest.Slots(2);
        var live = new ItemStack(Items.STONE);
        inv.slots[0] = live;
        var before = live.copy();
        inv.onCommit = () -> { throw new IllegalStateException("simulated onRootCommit error"); };
        assertThrows(RuntimeException.class, () -> GunAttachmentChange.applyAndReturn(live, before, changed(live),
                new ItemStack(Items.DIRT), inv, 0, stack -> fail("no toss")));
        // Characterization, not a success guarantee: both changes have already been committed.
        assertTrue(inv.slots[1].is(Items.DIRT));
        assertEquals(Component.literal("changed"), live.get(DataComponents.CUSTOM_NAME));
        assertEquals(Transaction.Lifecycle.NONE, Transaction.getLifecycle());
    }
}
