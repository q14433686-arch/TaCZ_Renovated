package com.tacz.guns.util;

import com.tacz.guns.api.item.IAmmoBox;
import com.tacz.guns.api.item.ammo.AmmoSourceRegistry;
import com.tacz.guns.init.ModItems;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import net.neoforged.testframework.junit.EphemeralTestServerProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.*;

/** The quick-unload refund must not debit a gun for a copy that never reached its slot. */
@ExtendWith(EphemeralTestServerProvider.class)
class AmmoBoxReplacementTest {
    // The provider starts a shared datapack-loading test server; the server
    // parameter is needed to trigger it before creating any 26.3 ItemStacks.
    @BeforeAll static void loadItemComponents(MinecraftServer server) {
        assertNotNull(server);
    }

    @Test void replacesTheSingletonSlot() {
        var inventory = new SimpleContainer(1);
        inventory.setItem(0, new ItemStack(Items.STONE));
        var handler = VanillaContainerWrapper.of(inventory);
        assertTrue(GunAmmoUnloadHelper.replaceSingleBox(handler, 0, new ItemStack(Items.DIRT)));
        assertTrue(ItemUtil.getStack(handler, 0).is(Items.DIRT));
    }

    @Test void looseRefundsStackBeforeUsingEmptySlots() {
        var inventory = new SimpleContainer(2);
        inventory.setItem(1, new ItemStack(Items.STONE, 60));
        var handler = VanillaContainerWrapper.of(inventory);
        assertEquals(10, GunAmmoUnloadHelper.insertStacking(handler, new ItemStack(Items.STONE, 10)));
        assertEquals(64, inventory.getItem(1).getCount());
        assertEquals(6, inventory.getItem(0).getCount());
    }

    @Test void multiStackRefundAccountsForEveryRound() {
        var inventory = new SimpleContainer(3);
        var handler = VanillaContainerWrapper.of(inventory);
        var inserted = new int[1];
        assertEquals(129, GunAmmoUnloadHelper.settleLooseStacks(handler, new ItemStack(Items.STONE), 64, 129,
                () -> inserted[0]++, stack -> fail("empty slots should fit every stack")));
        assertEquals(3, inserted[0]);
        assertEquals(64, inventory.getItem(0).getCount());
        assertEquals(64, inventory.getItem(1).getCount());
        assertEquals(1, inventory.getItem(2).getCount());
    }

    @Test void rejectedOverflowIsNotSettled() {
        var inventory = new SimpleContainer(1);
        inventory.setItem(0, new ItemStack(Items.STONE, 62));
        var handler = VanillaContainerWrapper.of(inventory);
        var offered = new int[1];
        assertEquals(2, GunAmmoUnloadHelper.settleLooseStacks(handler, new ItemStack(Items.STONE), 64, 5,
                () -> {}, stack -> { offered[0] = stack.getCount(); return false; }));
        assertEquals(3, offered[0]);
        assertEquals(64, inventory.getItem(0).getCount());
    }

    @Test void acceptedOverflowTransfersTheOfferedCountEvenIfTheReceiverMutatesIt() {
        var inventory = new SimpleContainer(0);
        var handler = VanillaContainerWrapper.of(inventory);
        assertEquals(5, GunAmmoUnloadHelper.settleLooseStacks(handler, new ItemStack(Items.STONE), 64, 5,
                () -> fail("no inventory slots"), stack -> { stack.setCount(0); return true; }));
    }

    @Test void infiniteBoxDoesNotRequireAWriteableInventorySlot() {
        var inventory = new SimpleContainer(1);
        var box = new ItemStack(ModItems.AMMO_BOX.get());
        ((IAmmoBox) box.getItem()).setCreative(box, true);
        inventory.setItem(0, box);
        var gun = new ItemStack(ModItems.MODERN_KINETIC_GUN.get());
        var delegate = VanillaContainerWrapper.of(inventory);
        assertEquals(12, AmmoSourceRegistry.consumeAmmo(rejectingInsert(delegate), gun, 12));
        var after = ItemUtil.getStack(delegate, 0);
        assertEquals(1, after.getCount());
        assertTrue(((IAmmoBox) after.getItem()).isAllTypeCreative(after));
    }

    @Test void rejectedReplacementRollsBackAndMultipleItemsAreNotRewritten() {
        var inventory = new SimpleContainer(1);
        inventory.setItem(0, new ItemStack(Items.STONE));
        var delegate = VanillaContainerWrapper.of(inventory);
        assertFalse(GunAmmoUnloadHelper.replaceSingleBox(rejectingInsert(delegate), 0, new ItemStack(Items.DIRT)));
        assertTrue(ItemUtil.getStack(delegate, 0).is(Items.STONE));
        inventory.setItem(0, new ItemStack(Items.STONE, 2));
        assertFalse(GunAmmoUnloadHelper.replaceSingleBox(delegate, 0, new ItemStack(Items.DIRT)));
        assertEquals(2, ItemUtil.getStack(delegate, 0).getCount());
    }

    private static ResourceHandler<ItemResource> rejectingInsert(ResourceHandler<ItemResource> delegate) {
        return new ResourceHandler<>() {
            @Override public int size() { return delegate.size(); }
            @Override public ItemResource getResource(int index) { return delegate.getResource(index); }
            @Override public long getAmountAsLong(int index) { return delegate.getAmountAsLong(index); }
            @Override public long getCapacityAsLong(int index, ItemResource resource) { return delegate.getCapacityAsLong(index, resource); }
            @Override public boolean isValid(int index, ItemResource resource) { return delegate.isValid(index, resource); }
            @Override public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
                return delegate.extract(index, resource, amount, transaction);
            }
            @Override public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) { return 0; }
        };
    }
}
