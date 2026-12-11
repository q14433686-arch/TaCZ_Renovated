package com.tacz.guns.inventory;

import com.tacz.guns.network.message.ClientMessageAmmoStorageClick;
import com.tacz.guns.network.message.ClientMessageAmmoStorageInteract;
import com.tacz.guns.network.message.ServerMessageAmmoStorageContents;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.RegistryOps;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.TagValueInput;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Contract tests for the NeoForge transfer-API port of the ammo storage inventory
 * (Fabric Storage/SnapshotParticipant → {@code ResourceHandler<ItemResource>} +
 * {@code SnapshotJournal}) and for the three ammo storage payload codecs.
 *
 * <p>Same headless bootstrap as {@code OemItemComponentTest}: bind empty default data
 * components so real {@link ItemStack}s can be constructed in a bare JUnit process.
 */
class AmmoStorageInventoryTest {
    private static final Predicate<ItemStack> VALIDATOR = stack -> stack.is(Items.GOLD_INGOT);
    private static final ToIntFunction<ItemStack> STACK_SIZE = stack -> 64;

    @BeforeAll
    static void bindDefaultItemComponents() {
        for (var item : BuiltInRegistries.ITEM) {
            var holder = item.builtInRegistryHolder();
            if (!holder.areComponentsBound()) {
                holder.bindComponents(DataComponentMap.EMPTY);
            }
        }
    }

    private static ItemStack gold() {
        return new ItemStack(Items.GOLD_INGOT);
    }

    /**
     * The headless bootstrap binds EMPTY default components, so a plain stack's
     * {@code getMaxStackSize()} falls back to 1 (NeoForge IItemExtension
     * {@code getOrDefault(MAX_STACK_SIZE, 1)}) and would collapse moveToInventory's
     * per-slot limit. Real in-game stacks carry the component (64) by default; only the
     * vanilla-limit test needs it, while codec roundtrips compare component-free samples.
     */
    private static ItemStack goldWithMaxStack() {
        ItemStack stack = gold();
        stack.set(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE, 64);
        return stack;
    }

    private static ItemStack goldWithCount(int count) {
        ItemStack stack = gold();
        stack.setCount(count);
        return stack;
    }

    private static AmmoStorageInventory inventory(int capacityStacks, AtomicInteger changes) {
        return new AmmoStorageInventory(27, () -> capacityStacks, VALIDATOR, STACK_SIZE,
                changes == null ? () -> {} : changes::incrementAndGet);
    }

    // ------------------------------------------------------------------
    // Bulk menu/block API
    // ------------------------------------------------------------------

    @Test
    void bulkInsertClampsToVariantCapacityAndNotifiesOnce() {
        AtomicInteger changes = new AtomicInteger();
        AmmoStorageInventory inv = inventory(2, changes);
        assertEquals(128, inv.insert(goldWithCount(300), false), "2 stacks of 64 is the whole budget");
        assertEquals(2, inv.getUsedStacks(), "128 rounds occupy 2 stacks at 64 per stack");
        assertEquals(0, inv.insert(goldWithCount(1), false), "capacity is exhausted");
        assertEquals(1, changes.get(), "one bulk insert that stored anything notifies exactly once");
        assertEquals(1, inv.getUsedTypes());
        assertEquals(15, inv.getComparatorSignal(), "full handler reports the vanilla strong signal (15)");
    }

    @Test
    void bulkInsertRejectsInvalidItemsAndEmptyStacks() {
        AtomicInteger changes = new AtomicInteger();
        AmmoStorageInventory inv = inventory(2, changes);
        assertEquals(0, inv.insert(new ItemStack(Items.DIAMOND), false), "validator must reject non-ammo");
        assertEquals(0, inv.insert(ItemStack.EMPTY, false));
        assertEquals(0, changes.get());
        assertEquals(0, inv.getComparatorSignal(), "empty handler reports zero");
    }

    @Test
    void bulkExtractReturnsExactCountsAndClearsEntries() {
        AmmoStorageInventory inv = inventory(2, null);
        inv.insert(goldWithCount(100), false);
        ItemStack first = inv.extract(gold(), 40, false);
        assertEquals(40, first.getCount());
        assertEquals(60, inv.getAmountAsLong(0));
        ItemStack rest = inv.extract(gold(), 500, false);
        assertEquals(60, rest.getCount(), "extraction never returns more than stored");
        assertTrue(inv.extract(gold(), 1, false).isEmpty(), "drained entry disappears");
        assertEquals(0, inv.getUsedStacks());
        assertEquals(0, inv.getComparatorSignal());
    }

    @Test
    void simulateDoesNotMutate() {
        AmmoStorageInventory inv = inventory(2, null);
        inv.insert(goldWithCount(10), false);
        ItemStack simulated = inv.extract(gold(), 5, true);
        assertEquals(5, simulated.getCount());
        assertEquals(10, inv.getAmountAsLong(0), "simulate=true must leave the entry untouched");
    }

    @Test
    void moveToInventoryOnlyMovesWhatFits() {
        AmmoStorageInventory inv = inventory(4, null);
        ItemStack storable = goldWithMaxStack();
        storable.setCount(200);
        inv.insert(storable, false);
        ArrayContainer target = new ArrayContainer(9);
        int moved = inv.moveToInventory(target, 9, goldWithMaxStack(), 100);
        assertEquals(100, moved);
        assertEquals(64, target.getItem(8).getCount(), "vanilla stack limit applies per slot");
        assertEquals(36, target.getItem(7).getCount(), "the remainder lands in the next free slot");
        assertEquals(2, inv.getUsedStacks(), "100 rounds moved out leave 2 stacks (200 - 100 = 100 rounds)");
    }

    // ------------------------------------------------------------------
    // ResourceHandler + SnapshotJournal (hopper/automation surface)
    // ------------------------------------------------------------------

    @Test
    void transferInsertAndCommitKeepStateAndNotifyOnce() {
        AtomicInteger changes = new AtomicInteger();
        AmmoStorageInventory inv = inventory(2, changes);
        ItemResource gold = ItemResource.of(gold());
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(10, inv.insert(0, gold, 10, tx));
            tx.commit();
        }
        assertEquals(10, inv.getAmountAsLong(0));
        assertEquals(ItemResource.of(gold()), inv.getResource(0), "resource mirrors the stored variant");
        assertEquals(1, changes.get(), "root commit fires the change callback exactly once");
    }

    @Test
    void transferInsertWithoutCommitRollsBack() {
        AtomicInteger changes = new AtomicInteger();
        AmmoStorageInventory inv = inventory(2, changes);
        ItemResource gold = ItemResource.of(gold());
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(10, inv.insert(0, gold, 10, tx));
            // No commit: closing the transaction must revert the entry.
        }
        assertEquals(0, inv.getAmountAsLong(0), "uncommitted insert must roll back");
        assertEquals(0, inv.getUsedStacks());
        assertEquals(0, changes.get(), "aborted transactions never notify");
    }

    @Test
    void consolidationRuleKeepsOneVariantInOneIndex() {
        AmmoStorageInventory inv = inventory(4, null);
        ItemResource gold = ItemResource.of(gold());
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(64, inv.insert(0, gold, 64, tx));
            tx.commit();
        }
        assertTrue(inv.isValid(0, gold));
        assertFalse(inv.isValid(1, gold), "an empty index must not accept a variant that lives elsewhere");
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(0, inv.insert(1, gold, 10, tx), "insert into a foreign index is refused");
            tx.commit();
        }
        assertEquals(64, inv.getAmountAsLong(0));
        assertEquals(0, inv.getAmountAsLong(1));
    }

    @Test
    void transferExtractMatchesOnlyTheSameResource() {
        AmmoStorageInventory inv = inventory(2, null);
        ItemResource gold = ItemResource.of(gold());
        try (Transaction tx = Transaction.openRoot()) {
            inv.insert(0, gold, 30, tx);
            tx.commit();
        }
        ItemResource diamond = ItemResource.of(new ItemStack(Items.DIAMOND));
        try (Transaction tx = Transaction.openRoot()) {
            assertEquals(0, inv.extract(0, diamond, 5, tx), "mismatched resource extracts nothing");
            assertEquals(12, inv.extract(0, gold, 12, tx));
            tx.commit();
        }
        assertEquals(18, inv.getAmountAsLong(0));
    }

    @Test
    void capacityAndValidityContracts() {
        AmmoStorageInventory inv = inventory(2, null);
        ItemResource gold = ItemResource.of(gold());
        ItemResource diamond = ItemResource.of(new ItemStack(Items.DIAMOND));
        ItemResource blank = ItemResource.EMPTY;
        assertEquals(0, inv.getCapacityAsLong(0, diamond), "invalid resource reports zero capacity");
        assertTrue(inv.getCapacityAsLong(0, blank) >= 128,
                "empty resource returns the general per-index capacity hint");
        assertTrue(inv.getCapacityAsLong(0, gold) >= 128,
                "empty index reports the whole per-variant budget as a hint");
        assertThrows(IndexOutOfBoundsException.class, () -> inv.isValid(-1, gold));
        assertThrows(IndexOutOfBoundsException.class, () -> inv.getAmountAsLong(27));
        assertThrows(IllegalArgumentException.class, () -> {
            try (Transaction tx = Transaction.openRoot()) {
                inv.insert(0, blank, 1, tx);
            }
        }, "blank resources are a contract violation, not a silent no-op");
        assertThrows(IllegalArgumentException.class, () -> {
            try (Transaction tx = Transaction.openRoot()) {
                inv.insert(0, gold, -1, tx);
            }
        }, "negative amounts are a contract violation");
    }

    @Test
    void saveLoadRoundTripKeepsStock() {
        AmmoStorageInventory inv = inventory(4, null);
        inv.insert(goldWithCount(90), false);

        // Hand-build the exact NBT shape production save() writes: ValueOutput cannot be
        // constructed headless, but load() must accept Entries=[{Slot, Stack, Count}].
        var entryTag = new CompoundTag();
        entryTag.putInt("Slot", 0);
        var ops = RegistryOps.create(NbtOps.INSTANCE, RegistryAccess.EMPTY);
        entryTag.put("Stack", ItemStack.CODEC.encodeStart(ops, gold()).result().orElseThrow());
        entryTag.putLong("Count", 90L);
        var list = new ListTag();
        list.add(entryTag);
        var tag = new CompoundTag();
        tag.put("Entries", list);

        AmmoStorageInventory restored = inventory(4, null);
        restored.load(TagValueInput.create(ProblemReporter.DISCARDING, RegistryAccess.EMPTY, tag),
                stack -> stack.is(Items.GOLD_INGOT));
        assertEquals(90, restored.getAmountAsLong(0), "stock survives the save/load shape");
        assertEquals(2, restored.getUsedStacks(), "90 rounds occupy 2 stacks at 64 per stack");
    }

    // ------------------------------------------------------------------
    // Payload codecs
    // ------------------------------------------------------------------

    @Test
    void clickPayloadRoundTrips() {
        var request = new ClientMessageAmmoStorageClick(7, 3, AmmoStorageMenu.Action.PICKUP_HALF);
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            ClientMessageAmmoStorageClick.STREAM_CODEC.encode(buffer, request);
            assertEquals(request, ClientMessageAmmoStorageClick.STREAM_CODEC.decode(buffer));
            assertEquals(0, buffer.readableBytes(), "the packet must consume precisely its own fields");
        } finally {
            buffer.release();
        }
    }

    @Test
    void interactPayloadRoundTrips() {
        var request = new ClientMessageAmmoStorageInteract(new BlockPos(1, 2, 3));
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            ClientMessageAmmoStorageInteract.STREAM_CODEC.encode(buffer, request);
            assertEquals(request, ClientMessageAmmoStorageInteract.STREAM_CODEC.decode(buffer));
            assertEquals(0, buffer.readableBytes());
        } finally {
            buffer.release();
        }
    }

    @Test
    void contentsPayloadRoundTripsEntries() {
        var entry = new AmmoStorageEntry(5, gold(), 1234L, 56L);
        var message = new ServerMessageAmmoStorageContents(11, 216, 20, List.of(entry));
        // ItemStack codecs resolve the item registry through the buf's RegistryAccess;
        // EMPTY throws "Missing registry: minecraft:item" on encode.
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(),
                RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
        try {
            ServerMessageAmmoStorageContents.STREAM_CODEC.encode(buffer, message);
            var decoded = ServerMessageAmmoStorageContents.STREAM_CODEC.decode(buffer);
            assertEquals(11, decoded.containerId());
            assertEquals(216, decoded.capacityStacks());
            assertEquals(20, decoded.usedStacks());
            assertEquals(1, decoded.entries().size());
            var decodedEntry = decoded.entries().get(0);
            assertEquals(entry.id(), decodedEntry.id(), "entry identity survives the wire");
            assertEquals(entry.count(), decodedEntry.count(), "stock count survives the wire");
            assertEquals(entry.remainingCapacity(), decodedEntry.remainingCapacity(), "capacity survives the wire");
            assertEquals(entry.sample().getItem(), decodedEntry.sample().getItem(), "sample item survives the wire");
            assertEquals(entry.sample().getCount(), decodedEntry.sample().getCount(), "sample stack size survives the wire");
            assertEquals(entry.sample().getComponents(), decodedEntry.sample().getComponents(),
                    "sample components survive the wire");
            assertEquals(0, buffer.readableBytes());
        } finally {
            buffer.release();
        }
    }

    @Test
    void contentsPayloadRejectsOversizedEntryList() {
        var buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        try {
            buffer.writeVarInt(1);
            buffer.writeVarInt(216);
            buffer.writeVarLong(0);
            buffer.writeVarInt(AmmoStorageMenu.STORAGE_SLOT_COUNT + 1);
            assertThrows(io.netty.handler.codec.DecoderException.class,
                    () -> ServerMessageAmmoStorageContents.STREAM_CODEC.decode(buffer),
                    "hostile entry counts must fail decode, not allocate");
        } finally {
            buffer.release();
        }
    }

    // ------------------------------------------------------------------
    // Fixtures
    // ------------------------------------------------------------------

    /** Minimal vanilla container standing in for a player inventory in moveToInventory tests. */
    private static final class ArrayContainer implements Container {
        private final ItemStack[] items;

        private ArrayContainer(int size) {
            this.items = new ItemStack[size];
            for (int i = 0; i < size; i++) {
                items[i] = ItemStack.EMPTY;
            }
        }

        @Override
        public int getContainerSize() {
            return items.length;
        }

        @Override
        public boolean isEmpty() {
            for (ItemStack item : items) {
                if (!item.isEmpty()) return false;
            }
            return true;
        }

        @Override
        public ItemStack getItem(int slot) {
            return items[slot];
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            ItemStack stack = items[slot];
            if (stack.isEmpty()) return ItemStack.EMPTY;
            ItemStack split = stack.split(amount);
            if (stack.isEmpty()) items[slot] = ItemStack.EMPTY;
            return split;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            ItemStack stack = items[slot];
            items[slot] = ItemStack.EMPTY;
            return stack;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            items[slot] = stack;
        }

        @Override
        public void setChanged() {
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public void clearContent() {
            for (int i = 0; i < items.length; i++) {
                items[i] = ItemStack.EMPTY;
            }
        }
    }
}
