package net.neoforged.neoforge.transfer.item;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/** Minimal per-slot test double; this is NOT NeoForge's real container wrapper. */
public class VanillaContainerWrapper {
    public static ResourceHandler<ItemResource> of(Inventory inventory) { return inventory.handler; }
    public static ResourceHandler<ItemResource> of(SimpleContainer container) { return new Wrapper(container); }

    private static class Wrapper implements ResourceHandler<ItemResource> {
        final SimpleContainer container;
        final SlotJournal[] journals;
        Wrapper(SimpleContainer container) {
            this.container = container;
            journals = new SlotJournal[container.slots.length];
            for (int i = 0; i < journals.length; i++) journals[i] = new SlotJournal(i);
        }
        private final class SlotJournal extends SnapshotJournal<ItemStack> {
            final int index;
            SlotJournal(int index) { this.index = index; }
            @Override protected ItemStack createSnapshot() { return container.getItem(index).copy(); }
            @Override protected void revertToSnapshot(ItemStack snapshot) { container.setItem(index, snapshot); }
        }
        public int size() { return container.slots.length; }
        public ItemResource getResource(int i) { return ItemResource.of(container.getItem(i)); }
        public long getAmountAsLong(int i) { return container.getItem(i).getCount(); }
        public long getCapacityAsLong(int i, ItemResource resource) { return 64; }
        public boolean isValid(int i, ItemResource resource) { return true; }
        public int extract(int i, ItemResource resource, int amount, TransactionContext tx) {
            var old = container.getItem(i);
            if (!getResource(i).equals(resource)) return 0;
            int n = Math.min(amount, old.getCount());
            if (n > 0) {
                journals[i].updateSnapshots(tx);
                container.setItem(i, old.copyWithCount(old.getCount() - n));
            }
            return n;
        }
        public int insert(int i, ItemResource resource, int amount, TransactionContext tx) {
            var old = container.getItem(i);
            if (resource.isEmpty() || (!old.isEmpty() && !getResource(i).equals(resource))) return 0;
            int limit = resource.toStack(1).getMaxStackSize();
            int n = Math.min(amount, limit - old.getCount());
            if (n > 0) {
                journals[i].updateSnapshots(tx);
                container.setItem(i, resource.toStack(old.getCount() + n));
            }
            return n;
        }
    }
}
