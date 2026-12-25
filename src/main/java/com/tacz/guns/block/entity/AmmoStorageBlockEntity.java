package com.tacz.guns.block.entity;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.neoforged.neoforge.common.extensions.IMenuProviderExtension;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.block.AmmoStorageBlock;
import com.tacz.guns.init.ModBlocks;
import com.tacz.guns.inventory.AmmoStorageInventory;
import com.tacz.guns.inventory.AmmoStorageMenu;
import com.tacz.guns.util.AmmoStorageHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class AmmoStorageBlockEntity extends BlockEntity implements MenuProvider, IMenuProviderExtension {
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

    @Override
    public Component getDisplayName() {
        return Component.translatable("gui.tacz.ammo_storage.title");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new AmmoStorageMenu(id, inventory, this);
    }

    /** NeoForge Transfer API 入口，由 {@code CapabilityRegistry} 注册到 {@code Capabilities.Item.BLOCK}。 */
    public ResourceHandler<ItemResource> getItemStorage(@Nullable Direction side) {
        return inventory.storage;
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

    /** 26.4：NeoForge 不再接受 openMenu(provider, buffer)，客户端开局数据由此写入。 */
    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(getBlockPos());
    }
}
