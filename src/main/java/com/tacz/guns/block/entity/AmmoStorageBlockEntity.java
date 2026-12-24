package com.tacz.guns.block.entity;

import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.block.AmmoStorageBlock;
import com.tacz.guns.init.ModBlocks;
import com.tacz.guns.inventory.AmmoStorageInventory;
import com.tacz.guns.util.AmmoStorageHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.List;

/**
 * Ammo storage block entity. NeoForge adaptation: sister {@code ExtendedScreenHandlerFactory}/{@code SidedStorageBlockEntity}
 * and {@code FabricBlockEntityTypeBuilder} TYPE are removed. The menu is opened by {@code AmmoStorageBlock}
 * via {@code SimpleMenuProvider} + {@code ServerPlayer#openMenu}; the entity type is registered through
 * {@code ModBlocks.TILE_ENTITIES} (constructor uses {@code ModBlocks.AMMO_STORAGE_BE.get()}). Side storage
 * (hopper/pipe access) has no established target capability pattern yet and is not wired here.
 */
public class AmmoStorageBlockEntity extends BlockEntity {
    public static final int MAX_AMMO_TYPES = 27;

    private final AmmoStorageInventory inventory = new AmmoStorageInventory(MAX_AMMO_TYPES, this::getCapacityStacks,
            AmmoStorageHelper::isValidAmmo, AmmoStorageHelper::getStackSize, this::onInventoryChanged);

    public AmmoStorageBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.AMMO_STORAGE_BE.get(), pos, state);
    }

    public int insertAmmo(ItemStack stack, boolean simulate) {
        return inventory.insert(stack, simulate);
    }

    public ItemStack extractAmmo(ItemStack sample, int count, boolean simulate) {
        return inventory.extract(sample, count, simulate);

    }

    public ItemStack extractAmmo(Identifier ammoId, int count, boolean simulate) {
        for (AmmoStorageInventory.Content content : inventory.getContents()) {
            if (ammoId.equals(AmmoStorageHelper.getAmmoId(content.sample()))) {
                // Never combine differently tagged ammo into one returned ItemStack.
                return inventory.extract(content.sample(), count, simulate);
            }
        }
        return ItemStack.EMPTY;
    }

    public int moveAmmoToInventory(Container target, int targetSlots, ItemStack sample, int count) {
        return inventory.moveToInventory(target, targetSlots, sample, count);
    }

    public List<AmmoStorageInventory.Content> getContents() {
        return inventory.getContents();
    }

    public long getInventoryRevision() {
        return inventory.getRevision();
    }

    public long getUsedStacks() {
        return inventory.getUsedStacks();
    }

    public long getRemainingCapacity(ItemStack sample) {
        return inventory.getRemainingCapacity(sample);
    }

    public int getComparatorSignal() {
        return inventory.getComparatorSignal();
    }

    public boolean stillValid(Player player) {
        return level != null && player.level() == level && !isRemoved() && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D, worldPosition.getZ() + 0.5D) <= 64;
    }

    @Override
    public void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        inventory.load(input, stack -> stack.getItem() instanceof IAmmo);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        inventory.save(output);
    }

    private void onInventoryChanged() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
        // Contents are sent only to open menus, never through block-entity/chunk synchronization.
    }

    public int getCapacityStacks() {
        return getBlockState().getBlock() instanceof AmmoStorageBlock storage
                ? storage.getCapacityStacks() : AmmoStorageBlock.IRON_CAPACITY_STACKS;
    }
}
