package com.tacz.guns.inventory;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.TransferPreconditions;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import java.util.*;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

// 弹药库的特殊库存。不作为标准的容器提供，避免被按格意外操作；对外只通过 NeoForge Transfer API
// （ResourceHandler<ItemResource>）暴露，不实现任何 Forge 旧 IItemHandler 门面。
public class AmmoStorageInventory {
    private final Entry[] entries;
    private final IntSupplier capacityStacks;
    private final Predicate<ItemStack> validator;
    private final ToIntFunction<ItemStack> stackSize;
    private final Runnable onChanged;
    private long revision;

    public final NeoForgeStorage storage;

    public AmmoStorageInventory(int types, IntSupplier capacityStacks, Predicate<ItemStack> validator,
                                ToIntFunction<ItemStack> stackSize, Runnable onChanged) {
        this.entries = new Entry[types];
        this.capacityStacks = capacityStacks;
        this.validator = validator;
        this.stackSize = stackSize;
        this.onChanged = onChanged;
        this.storage = new NeoForgeStorage();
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
        int inserted = slot < 0 ? 0 : (int) insertIntoSlot(slot, stack, stack.getCount(), simulate);
        if (!simulate && inserted > 0) {
            changed();
        }
        return inserted;
    }

    public int getSlots() {
        return entries.length;
    }

    public ItemStack getStackInSlot(int slot) {
        Entry entry = getEntry(slot);
        // ItemStack can only express an int. Bulk contents and saves retain the full long count.
        return entry == null ? ItemStack.EMPTY : entry.sample.copyWithCount((int) Math.min(Integer.MAX_VALUE, entry.count));
    }

    public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
        if (!isItemValid(slot, stack)) {
            return stack;
        }
        int inserted = (int) insertIntoSlot(slot, stack, stack.getCount(), simulate);
        if (!simulate && inserted > 0) {
            changed();
        }
        return inserted == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - inserted);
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

    public ItemStack extractItem(int slot, int amount, boolean simulate) {
        Entry entry = getEntry(slot);
        if (entry == null || amount <= 0) {
            return ItemStack.EMPTY;
        }
        return extractFromSlot(slot, Math.min(amount, Math.max(0, entry.sample.getMaxStackSize())), simulate);
    }

    /**
     * Bulk API; unlike IItemHandler extraction, this may return more than one stack.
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

    public boolean isItemValid(int slot, ItemStack stack) {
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
     * NeoForge Transfer API 视图：每个槽位是一种弹药，事务内可回滚。
     * 语义与姊妹线 Fabric {@code Storage<ItemVariant>} 一致：同种弹药只占一个槽位，
     * 插入受全局剩余容量约束，提交根事务后才触发 {@link #changed()}。
     */
    public class NeoForgeStorage extends SnapshotJournal<Entry[]> implements ResourceHandler<ItemResource> {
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
            Entry entry = getEntry(index);
            if (resource.isEmpty()) {
                return entry == null ? 0L : entry.count;
            }
            ItemStack sample = resource.toStack();
            if (entry != null && !ItemStack.isSameItemSameComponents(entry.sample, sample)) {
                return 0L;
            }
            if (!validator.test(sample)) {
                return 0L;
            }
            long remaining = getRemainingCapacity(sample);
            return entry == null ? remaining : saturatedAdd(entry.count, remaining);
        }

        @Override
        public boolean isValid(int index, ItemResource resource) {
            if (resource.isEmpty() || index < 0 || index >= entries.length) {
                return false;
            }
            ItemStack sample = resource.toStack();
            if (!validator.test(sample)) {
                return false;
            }
            Entry entry = entries[index];
            if (entry != null && !ItemStack.isSameItemSameComponents(entry.sample, sample)) {
                return false;
            }
            int matching = findMatchingSlot(sample);
            return matching < 0 || matching == index;
        }

        @Override
        public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
            TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
            if (index < 0 || index >= entries.length) {
                return 0;
            }
            ItemStack sample = resource.toStack();
            if (!validator.test(sample)) {
                return 0;
            }
            Entry entry = entries[index];
            int matching = findMatchingSlot(sample);
            if ((entry != null && !ItemStack.isSameItemSameComponents(entry.sample, sample))
                    || (matching >= 0 && matching != index)) {
                return 0;
            }
            long inserted = Math.min(amount, getRemainingCapacity(sample));
            if (inserted <= 0) {
                return 0;
            }
            updateSnapshots(transaction);
            if (entry == null) {
                entries[index] = new Entry(sample, inserted);
            } else {
                entry.count += inserted;
            }
            return (int) inserted;
        }

        @Override
        public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
            TransferPreconditions.checkNonEmptyNonNegative(resource, amount);
            Entry entry = getEntry(index);
            if (entry == null || !ItemStack.isSameItemSameComponents(entry.sample, resource.toStack())) {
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
