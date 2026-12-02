package com.tacz.guns.api.item.nbt;

import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.ammo.AmmoSourceRegistry;
import com.tacz.guns.util.ItemNbtUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;

/** Production accessor, custom-data utility and ammo-source code against component/inventory doubles. */
public final class AmmoBoxComponentTest {
    private static final Identifier AMMO = Identifier.parse("fixture:ammo");
    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
    private static final class Box implements AmmoBoxItemDataAccessor { }
    private static final class Gun implements IGun {
        public Identifier getGunId(ItemStack stack) { return Identifier.parse("fixture:gun"); }
    }
    private static final class ReadOnly implements IItemHandler {
        final ItemStack stack;
        ReadOnly(ItemStack stack) { this.stack = stack; }
        public int getSlots() { return 1; }
        public ItemStack getStackInSlot(int slot) { return stack; }
        public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
    }
    private static final class RejectingWrapper extends InvWrapper {
        int writes;
        RejectingWrapper(Inventory inventory) { super(inventory); }
        @Override public void setStackInSlot(int slot, ItemStack stack) {
            writes++;
            throw new UnsupportedOperationException("protected inventory");
        }
    }
    private static final class Guarded implements AmmoSourceRegistry.AmmoBoxSlotHandler {
        ItemStack stack;
        boolean writable = true, acceptCommit = true;
        Guarded(ItemStack stack) { this.stack = stack; }
        public int getSlots() { return 1; }
        public ItemStack getStackInSlot(int slot) { return stack; }
        public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
        public boolean canReplaceAmmoBox(int slot, ItemStack expected) {
            return writable && ItemStack.matches(stack, expected);
        }
        public boolean replaceAmmoBox(int slot, ItemStack expected, ItemStack replacement) {
            if (!writable || !acceptCommit || !ItemStack.matches(stack, expected)) return false;
            stack = replacement;
            return true;
        }
    }
    private static ItemStack finite(Box box, int amount) {
        ItemStack stack = new ItemStack(box);
        box.setAmmoId(stack, AMMO);
        box.setAmmoCount(stack, amount);
        return stack;
    }
    public static void main(String[] args) {
        Box box = new Box();
        ItemStack gun = new ItemStack(new Gun());
        Player owner = new Player();
        ItemStack original = finite(box, 7);
        check(box.isAmmoBoxOfGun(gun, original) && box.getAmmoCount(original) == 7, "real accessor recognizes typed finite box");
        var detachedTag = ItemNbtUtils.getTag(original);
        detachedTag.putInt(AmmoBoxItemDataAccessor.AMMO_COUNT_TAG, 99);
        check(box.getAmmoCount(original) == 7, "reading custom data returns a detached copy");
        owner.inventory.setItem(0, original);
        original.borrowed = true; // Models the MUST NOT modify getStackInSlot contract.
        check(AmmoSourceRegistry.hasAmmo(owner, gun), "player inventory sees matching finite box");
        check(AmmoSourceRegistry.consumeAmmo(owner, gun, 3) == 3, "three rounds consumed");
        ItemStack updated = owner.inventory.getItem(0);
        check(updated != original && box.getAmmoCount(original) == 7 && box.getAmmoCount(updated) == 4
                        && box.getAmmoId(updated).equals(AMMO) && owner.inventory.changes == 1,
                "component update installs a copy and marks the real owner inventory changed");
        updated.borrowed = true;
        check(AmmoSourceRegistry.consumeAmmo(owner, gun, 20) == 4, "consume only what remains");
        ItemStack depleted = owner.inventory.getItem(0);
        check(box.getAmmoCount(depleted) == 0 && box.getAmmoId(depleted).equals(DefaultAssets.EMPTY_AMMO_ID)
                        && box.getAmmoCount(updated) == 4 && owner.inventory.changes == 2
                        && !AmmoSourceRegistry.hasAmmo(owner, gun),
                "depletion clears id on a replacement, without altering the old component");

        ItemStack empty = finite(box, 0);
        owner.inventory.setItem(0, empty);
        check(!AmmoSourceRegistry.hasAmmo(owner, gun) && AmmoSourceRegistry.consumeAmmo(owner, gun, 5) == 0,
                "zero-count finite box is not ammo");
        ItemStack negative = finite(box, -8);
        owner.inventory.setItem(0, negative);
        check(!AmmoSourceRegistry.hasAmmo(owner, gun) && AmmoSourceRegistry.consumeAmmo(owner, gun, 5) == 0
                        && box.getAmmoCount(negative) == -8,
                "corrupt negative count cannot create ammunition");

        ItemStack readOnlyFinite = finite(box, 6);
        readOnlyFinite.borrowed = true;
        check(!AmmoSourceRegistry.hasAmmo(new ReadOnly(readOnlyFinite), gun)
                        && AmmoSourceRegistry.consumeAmmo(new ReadOnly(readOnlyFinite), gun, 5) == 0
                        && box.getAmmoCount(readOnlyFinite) == 6,
                "a nonmodifiable handler cannot safely consume a finite component box");
        owner.inventory.setItem(0, readOnlyFinite);
        RejectingWrapper protectedInventory = new RejectingWrapper(owner.inventory);
        check(!AmmoSourceRegistry.hasAmmo(protectedInventory, gun)
                        && AmmoSourceRegistry.consumeAmmo(protectedInventory, gun, 5) == 0
                        && protectedInventory.writes == 0 && owner.inventory.getItem(0) == readOnlyFinite,
                "an InvWrapper subclass cannot be assumed to permit direct slot replacement");
        InvWrapper vanillaWrapper = new InvWrapper(owner.inventory);
        check(AmmoSourceRegistry.consumeAmmo(vanillaWrapper, gun, 1) == 1
                        && box.getAmmoCount(owner.inventory.getItem(0)) == 5
                        && box.getAmmoCount(readOnlyFinite) == 6 && owner.inventory.changes == 3,
                "the standard InvWrapper over vanilla player inventory is explicitly supported");
        Guarded adapter = new Guarded(readOnlyFinite);
        adapter.writable = false;
        check(!AmmoSourceRegistry.hasAmmo(adapter, gun) && AmmoSourceRegistry.consumeAmmo(adapter, gun, 2) == 0,
                "custom slot adapter can refuse the read-only query");
        adapter.writable = true;
        adapter.acceptCommit = false;
        check(AmmoSourceRegistry.hasAmmo(adapter, gun) && AmmoSourceRegistry.consumeAmmo(adapter, gun, 2) == 0
                        && adapter.stack == readOnlyFinite && box.getAmmoCount(readOnlyFinite) == 6,
                "custom slot adapter's rejected commit cannot create ammo");
        adapter.acceptCommit = true;
        check(AmmoSourceRegistry.consumeAmmo(adapter, gun, 2) == 2 && adapter.stack != readOnlyFinite
                        && box.getAmmoCount(adapter.stack) == 4 && box.getAmmoCount(readOnlyFinite) == 6,
                "custom slot adapter may atomically install the component copy");

        // Return uses the same detached compare-and-replace contract as extraction.
        ItemStack refundBox = finite(box, 7);
        refundBox.borrowed = true;
        owner.inventory.setItem(0, refundBox);
        int changesBeforeRefund = owner.inventory.changes;
        check(AmmoSourceRegistry.returnAmmoToBox(new InvWrapper(owner.inventory), 0, AMMO, 16, 3, 99) == 41,
                "refund fills only the available finite-box capacity");
        check(box.getAmmoCount(refundBox) == 7 && box.getAmmoCount(owner.inventory.getItem(0)) == 48
                        && owner.inventory.getItem(0) != refundBox && owner.inventory.changes == changesBeforeRefund + 1,
                "refund installs a component copy and notifies the owner");
        Guarded rejectingRefund = new Guarded(refundBox);
        rejectingRefund.acceptCommit = false;
        check(AmmoSourceRegistry.returnAmmoToBox(rejectingRefund, 0, AMMO, 16, 3, 4) == 0
                        && rejectingRefund.stack == refundBox && box.getAmmoCount(refundBox) == 7,
                "failed replacement is not credited");
        check(AmmoSourceRegistry.returnAmmoToBox(new ReadOnly(refundBox), 0, AMMO, 16, 3, 4) == 0
                        && AmmoSourceRegistry.returnAmmoToBox(protectedInventory, 0, AMMO, 16, 3, 4) == 0
                        && protectedInventory.writes == 0,
                "read-only and untrusted wrappers cannot be written for refunds");
        rejectingRefund.acceptCommit = true;
        check(AmmoSourceRegistry.returnAmmoToBox(rejectingRefund, 0, Identifier.parse("fixture:wrong"), 16, 3, 4) == 0
                        && AmmoSourceRegistry.returnAmmoToBox(rejectingRefund, 0, AMMO, 16, 3, 4) == 4
                        && box.getAmmoCount(rejectingRefund.stack) == 11 && box.getAmmoCount(refundBox) == 7,
                "typed atomic adapter receives exactly the accepted rounds");
        ItemStack huge = finite(box, Integer.MAX_VALUE - 2);
        box.setAmmoLevel(huge, Integer.MAX_VALUE);
        huge.borrowed = true;
        Guarded hugeSlot = new Guarded(huge);
        check(AmmoSourceRegistry.returnAmmoToBox(hugeSlot, 0, AMMO, Integer.MAX_VALUE, Integer.MAX_VALUE, 50) == 2
                        && box.getAmmoCount(hugeSlot.stack) == Integer.MAX_VALUE,
                "saturating capacity cannot overflow for maximal configuration and level");
        ItemStack badLevel = finite(box, 1);
        ItemNbtUtils.updateTag(badLevel, tag -> tag.putInt(AmmoBoxItemDataAccessor.LEVEL_TAG, -1));
        check(AmmoSourceRegistry.returnAmmoToBox(new Guarded(badLevel), 0, AMMO, 16, 3, 4) == 0,
                "negative corrupt box levels are rejected");
        check(AmmoSourceRegistry.returnAmmoToBox(new Guarded(negative), 0, AMMO, 16, 3, 4) == 0,
                "negative corrupt box counts are rejected");

        ItemStack typedCreative = new ItemStack(box);
        box.setCreative(typedCreative, false);
        box.setAmmoId(typedCreative, AMMO);
        box.setAmmoCount(typedCreative, 1);
        var typedBefore = ItemNbtUtils.getTag(typedCreative);
        typedCreative.borrowed = true;
        check(box.isCreative(typedCreative) && !box.isAllTypeCreative(typedCreative)
                        && box.getAmmoCount(typedCreative) == Integer.MAX_VALUE
                        && AmmoSourceRegistry.hasAmmo(new ReadOnly(typedCreative), gun)
                        && AmmoSourceRegistry.consumeAmmo(new ReadOnly(typedCreative), gun, 999) == 999
                        && ItemNbtUtils.getTag(typedCreative).equals(typedBefore),
                "matching typed creative box remains unlimited and unchanged");
        ItemStack wrongType = new ItemStack(box);
        box.setCreative(wrongType, false);
        box.setAmmoId(wrongType, Identifier.parse("fixture:other"));
        check(!box.isAmmoBoxOfGun(gun, wrongType) && !AmmoSourceRegistry.hasAmmo(new ReadOnly(wrongType), gun),
                "typed creative box still checks ammunition ID");

        ItemStack allTypes = new ItemStack(box);
        box.setCreative(allTypes, true);
        var allBefore = ItemNbtUtils.getTag(allTypes);
        allTypes.borrowed = true;
        check(!box.isCreative(allTypes) && box.isAllTypeCreative(allTypes)
                        && box.isAmmoBoxOfGun(gun, allTypes) && box.getAmmoCount(allTypes) == Integer.MAX_VALUE
                        && AmmoSourceRegistry.consumeAmmo(new ReadOnly(allTypes), gun, 999) == 999
                        && ItemNbtUtils.getTag(allTypes).equals(allBefore),
                "all-type creative box is infinite without writing an ID or count");
        System.out.println("Production ammo-box accessor and component-copy tests passed against game stubs");
    }
}
