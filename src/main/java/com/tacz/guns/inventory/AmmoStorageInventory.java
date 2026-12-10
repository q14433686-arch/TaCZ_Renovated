package com.tacz.guns.inventory;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import org.jetbrains.annotations.NotNull;

import java.util.*;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

/**
 * 弹药库的特殊库存。不作为标准的容器提供，避免被按格意外操作，但仍作为
 * {@link net.neoforged.neoforge.transfer.ResourceHandler} 暴露给自动化与内部工具。
 *
 * <p>26.2 适配：Fabric {@code Storage}/{@code ItemVariant}/{@code SnapshotParticipant} 改为
 * NeoForge {@code ResourceHandler<ItemResource>}/{@code SnapshotJournal}。容量与计数仍以
 * {@code long} 保存（UI 与存档可超过 int），对外 handler API 按 26.2 契约使用 int。</p>
 */
public class AmmoStorageInventory {
    private final Entry[] entries;
    private final IntSupplier capacityStacks;
    private final Predicate<ItemStack> validator;
    private final ToIntFunction<ItemStack> stackSize;
    private final Runnable onChanged;
    private long revision;

    public final StorageHandler storage;

    public AmmoStorageInventory(int types, IntSupplier capacityStacks, Predicate<ItemStack> validator,
                                ToIntFunction<ItemStack> stackSize, Runnable onChanged) {
        this.entries = new Entry[types];
        this.capacityStacks = capacityStacks;
        this.validator = validator;
        this.stackSize = stackSize;
        this.onChanged = onChanged;
        this.storage = new StorageHandler();
    }

    public long getRevision() {
        return revision;
    }

    public int getCapacityStacks() {
        return Math.max(0, capacityStacks.getAsInt());
    }

    public long getUsedStacks() {
        long used = 0;
        for (Entry entry : entries) {
            if (entry != null) {
                used = saturatedAdd(used, stacksFor(entry.count, entry.sample));
            }
        }
        return used;
    }

    public int getUsedTypes() {
        int used = 0;
        for (Entry entry : entries) {
            if (entry != null) {
                used++;
            }
        }
        return used;
    }

    /**
     * Includes unused space in this variant's partially filled final stack.
     */
    public long getRemainingCapacity(ItemStack sample) {
        if (sample.isEmpty() || !validator.test(sample)) {
            return 0;
        }
        int slot = findMatchingSlot(sample);
        if (slot < 0 && findEmptySlot() < 0) {
            return 0;
        }
        long used = getUsedStacks();
        int capacity = getCapacityStacks();
        if (used > capacity) {
            // A data reload may reduce capacity or stack sizes. Keep stock, but block insertion.
            return 0;
        }
        long count = slot < 0 ? 0 : entries[slot].count;
        long availableStacks = capacity - used + stacksFor(count, sample);
        return Math.max(0, availableStacks * getStackSize(sample) - count);
    }

    public int insert(ItemStack stack, boolean simulate) {
        if (stack.isEmpty() || !validator.test(stack)) {
            return 0;
        }
        int slot = findMatchingSlot(stack);
        if (slot < 0) {
            slot = findEmptySlot();
        }
        long inserted = slot < 0 ? 0 : insertIntoSlot(slot, stack, stack.getCount(), simulate);
        if (!simulate && inserted > 0) {
            changed();
        }
        return (int) Math.min(Integer.MAX_VALUE, inserted);
    }

    public int getSlots() {
        return entries.length;
    }

    public @NotNull ItemStack getStackInSlot(int slot) {
        Entry entry = getEntry(slot);
        // ItemStack can only express an int. Bulk contents and saves retain the full long count.
        return entry == null ? ItemStack.EMPTY : entry.sample.copyWithCount((int) Math.min(Integer.MAX_VALUE, entry.count));
    }

    private long insertIntoSlot(int slot, ItemStack sample, long amount, boolean simulate) {
        Entry entry = entries[slot];
        int matching = findMatchingSlot(sample);
        if (amount <= 0 || (entry != null && !ItemStack.isSameItemSameComponents(entry.sample, sample))
                || (matching >= 0 && matching != slot)) {
            return 0;
        }
        long inserted = Math.min(amount, getRemainingCapacity(sample));
        if (!simulate && inserted > 0) {
            if (entry == null) {
                entries[slot] = new Entry(sample.copyWithCount(1), inserted);
            } else {
                entry.count += inserted;
            }
        }
        return inserted;
    }

    public @NotNull ItemStack extractItem(int slot, int amount, boolean simulate) {
        Entry entry = getEntry(slot);
        if (entry == null || amount <= 0) {
            return ItemStack.EMPTY;
        }
        return extractFromSlot(slot, Math.min(amount, Math.max(0, entry.sample.getMaxStackSize())), simulate);
    }

    /**
     * Bulk API; unlike per-slot extraction, this may return more than one stack.
     */
    public ItemStack extract(ItemStack sample, int amount, boolean simulate) {
        int slot = sample.isEmpty() ? -1 : findMatchingSlot(sample);
        return slot < 0 ? ItemStack.EMPTY : extractFromSlot(slot, amount, simulate);
    }

    private ItemStack extractFromSlot(int slot, int amount, boolean simulate) {
        Entry entry = entries[slot];
        int extracted = (int) Math.min(Math.max(0, amount), entry.count);
        if (extracted == 0) {
            return ItemStack.EMPTY;
        }
        ItemStack result = entry.sample.copyWithCount(extracted);
        if (!simulate) {
            entry.count -= extracted;
            if (entry.count == 0) {
                entries[slot] = null;
            }
            changed();
        }
        return result;
    }

    /**
     * Moves only what fits, on the server thread, without rolling back by slot index.
     */
    public int moveToInventory(Container target, int targetSlots, ItemStack sample, int amount) {
        if (sample.isEmpty() || amount <= 0) {
            return 0;
        }
        int remaining = amount;
        int end = Math.min(targetSlots, target.getContainerSize());
        for (int pass = 0; pass < 2 && remaining > 0; pass++) {
            for (int slot = end - 1; slot >= 0 && remaining > 0; slot--) {
                ItemStack existing = target.getItem(slot);
                if ((existing.isEmpty() != (pass == 1)) || !target.canPlaceItem(slot, sample)
                        || (!existing.isEmpty() && !ItemStack.isSameItemSameComponents(existing, sample))) {
                    continue;
                }
                int limit = Math.min(target.getMaxStackSize(), sample.getMaxStackSize());
                int accepted = Math.min(remaining, Math.max(0, limit - existing.getCount()));
                ItemStack extracted = extract(sample, accepted, false);
                if (!extracted.isEmpty()) {
                    target.setItem(slot, extracted.copyWithCount(existing.getCount() + extracted.getCount()));
                    remaining -= extracted.getCount();
                }
            }
        }
        int moved = amount - remaining;
        if (moved > 0) {
            target.setChanged();
        }
        return moved;
    }

    public int getSlotLimit(int slot) {
        if (slot < 0 || slot >= entries.length) {
            return 0;
        }
        Entry entry = entries[slot];
        return entry == null ? Integer.MAX_VALUE
                : (int) Math.min(Integer.MAX_VALUE, (long) getCapacityStacks() * getStackSize(entry.sample));
    }

    public boolean isItemValid(int slot, @NotNull ItemStack stack) {
        return slot >= 0 && slot < entries.length && !stack.isEmpty() && validator.test(stack);
    }

    public List<Content> getContents() {
        List<Content> result = new ArrayList<>();
        for (Entry entry : entries) {
            if (entry != null) {
                result.add(new Content(entry.sample.copy(), entry.count));
            }
        }
        return List.copyOf(result);
    }

    public int getComparatorSignal() {
        long used = getUsedStacks();
        int capacity = Math.max(1, getCapacityStacks());
        return used == 0 ? 0 : (int) (14L * Math.min(used, capacity) / capacity + 1);
    }

    public void save(ValueOutput output) {
        var list = output.childrenList("Entries");
        for (int slot = 0; slot < entries.length; slot++) {
            var entry = entries[slot];
            if (entry == null) continue;
            var tag = list.addChild();
            tag.putInt("Slot", slot);
            tag.store("Stack", ItemStack.CODEC, entry.sample);
            tag.putLong("Count", entry.count);
        }
    }

    /** Keep existing stock even when a pack is missing or capacity shrank; never apply that exemption to insert(). */
    public void load(ValueInput input, Predicate<ItemStack> restorable) {
        Arrays.fill(entries, null);
        var seen = new BitSet(entries.length);
        for (var tag : input.childrenListOrEmpty("Entries")) {
            int oldSlot = tag.getIntOr("Slot", -1);
            long count = tag.getLongOr("Count", 0L);
            if (oldSlot < 0 || oldSlot >= entries.length || seen.get(oldSlot) || count <= 0) continue;
            var stack = tag.read("Stack", ItemStack.CODEC).orElse(ItemStack.EMPTY);
            if (stack.isEmpty() || !restorable.test(stack)) continue;
            seen.set(oldSlot);
            int matching = findMatchingSlot(stack);
            if (matching < 0) entries[oldSlot] = new Entry(stack.copyWithCount(1), count);
            else entries[matching].count = saturatedAdd(entries[matching].count, count);
        }
        revision++;
    }

    private int getStackSize(ItemStack sample) {
        return Math.max(1, stackSize.applyAsInt(sample));
    }

    private long stacksFor(long count, ItemStack sample) {
        return count == 0 ? 0 : 1 + (count - 1) / getStackSize(sample);
    }

    private static long saturatedAdd(long left, long right) {
        return left > Long.MAX_VALUE - right ? Long.MAX_VALUE : left + right;
    }

    private int findMatchingSlot(ItemStack sample) {
        for (int slot = 0; slot < entries.length; slot++) {
            if (entries[slot] != null && ItemStack.isSameItemSameComponents(entries[slot].sample, sample)) {
                return slot;
            }
        }
        return -1;
    }

    private int findEmptySlot() {
        for (int slot = 0; slot < entries.length; slot++) {
            if (entries[slot] == null) {
                return slot;
            }
        }
        return -1;
    }

    private Entry getEntry(int slot) {
        return slot < 0 || slot >= entries.length ? null : entries[slot];
    }

    private void changed() {
        revision++;
        onChanged.run();
    }

    public record Content(ItemStack sample, long count) {
    }

    private static final class Entry {
        private final ItemStack sample;
        private long count;

        private Entry(ItemStack sample, long count) {
            this.sample = sample;
            this.count = count;
        }
    }

    /**
     * 26.2 的 transfer handler：容量/计数对外为 int，内部仍保留 long 计数。
     * 事务回滚由 {@link SnapshotJournal} 负责，根事务提交后才通知方块实体。
     */
    public class StorageHandler extends SnapshotJournal<Entry[]> implements net.neoforged.neoforge.transfer.ResourceHandler<ItemResource> {
        @Override
        public int size() {
            return entries.length;
        }

        @Override
        public ItemResource getResource(int index) {
            Entry entry = getEntry(index);
            return entry == null ? ItemResource.EMPTY : ItemResource.of(entry.sample);
        }

        @Override
        public long getAmountAsLong(int index) {
            Entry entry = getEntry(index);
            return entry == null ? 0L : entry.count;
        }

        @Override
        public long getCapacityAsLong(int index, ItemResource resource) {
            if (index < 0 || index >= entries.length || resource.isEmpty() || !validator.test(resource.toStack())) {
                return 0L;
            }
            // 容量按「整箱剩余空间 + 该变体已占格」计算，与 insert() 的实际可用量一致。
            return saturatedAdd(getRemainingCapacity(resource.toStack()), getAmountAsLong(index));
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            return index >= 0 && index < entries.length && !resource.isEmpty()
                    && validator.test(resource.toStack());
        }

        @Override
        public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
            net.neoforged.neoforge.transfer.TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
            if (index < 0 || index >= entries.length || this != storage) {
                return 0;
            }
            ItemStack sample = resource.toStack();
            if (!validator.test(sample)) {
                return 0;
            }
            Entry entry = entries[index];
            if (entry != null && !ItemResource.of(entry.sample).equals(resource)) {
                return 0;
            }
            long inserted = Math.min(amount, getRemainingCapacity(sample));
            if (inserted <= 0) {
                return 0;
            }
            updateSnapshots(transaction);
            if (entry == null) {
                entries[index] = new Entry(sample.copyWithCount(1), inserted);
            } else {
                entry.count += inserted;
            }
            return (int) Math.min(Integer.MAX_VALUE, inserted);
        }

        @Override
        public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
            net.neoforged.neoforge.transfer.TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
            Entry entry = getEntry(index);
            if (entry == null || !ItemResource.of(entry.sample).equals(resource)) {
                return 0;
            }
            long extracted = Math.min(amount, entry.count);
            if (extracted <= 0) {
                return 0;
            }
            updateSnapshots(transaction);
            entry.count -= extracted;
            if (entry.count == 0) {
                entries[index] = null;
            }
            return (int) extracted;
        }

        @Override
        protected Entry[] createSnapshot() {
            Entry[] snapshot = new Entry[entries.length];
            for (int i = 0; i < entries.length; i++) {
                snapshot[i] = entries[i] == null ? null : new Entry(entries[i].sample, entries[i].count);
            }
            return snapshot;
        }

        @Override
        protected void revertToSnapshot(Entry[] snapshot) {
            System.arraycopy(snapshot, 0, entries, 0, entries.length);
        }

        @Override
        protected void onRootCommit(Entry[] originalState) {
            changed();
        }
    }
}
