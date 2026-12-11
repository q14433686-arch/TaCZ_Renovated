package com.tacz.guns.block.entity;

import com.tacz.guns.config.util.GunPegboardItemConfigRead;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Clearable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.Arrays;

/**
 * Sister DisplayRackBlockEntity ported to NeoForge. Shared inventory of the display
 * blocks: one component-bearing item per active cell, not a hopper container.
 *
 * <p>Loader adaptations (all documented in {@code docs/records/SISTER_120_PARITY_GAPS_20261210.md}):
 * <ul>
 *   <li>Fabric {@code FabricValueInput/FabricValueOutput} byte-array accessors have no
 *       NeoForge {@code ValueInput}/{@code ValueOutput} equivalent - the {@code Rotations}
 *       payload persists as a String holding one {@code '0'..'7'} digit per slot (same
 *       values, different NBT type).</li>
 *   <li>Everything else - {@code childrenList}/{@code store}/{@code read} item payload,
 *       {@code preRemoveSideEffects} one-shot drops, {@code changedAndSync}, update
 *       tag/packet - is the vanilla 26.2 API used verbatim.</li>
 * </ul></p>
 */
public abstract class DisplayRackBlockEntity extends BlockEntity implements Clearable {
    public static final int GRID_SIZE = 4;
    public static final int SLOTS_PER_FACE = GRID_SIZE * GRID_SIZE;
    protected final ItemStack[] items;
    protected final byte[] rotations;

    protected DisplayRackBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int count) {
        super(type, pos, state);
        items = new ItemStack[count];
        Arrays.fill(items, ItemStack.EMPTY);
        rotations = new byte[count];
    }

    public final int slotCount() {
        return items.length;
    }

    protected boolean active(BlockState state, int slot) {
        return slot >= 0 && slot < slotCount();
    }

    public abstract Direction getSlotFacing(BlockState state, int slot);

    public abstract boolean isGlowing();

    public final ItemStack getItem(int slot) {
        return active(getBlockState(), slot) ? items[slot] : ItemStack.EMPTY;
    }

    public final int getRotation(int slot) {
        return active(getBlockState(), slot) ? rotations[slot] & 7 : 0;
    }

    public final boolean setItem(int slot, ItemStack stack) {
        if (!active(getBlockState(), slot) || !items[slot].isEmpty() || !GunPegboardItemConfigRead.canPlace(stack)) return false;
        items[slot] = stack.copyWithCount(1);
        rotations[slot] = 0;
        changedAndSync();
        return true;
    }

    public final boolean rotateItem(int slot) {
        if (getItem(slot).isEmpty()) return false;
        rotations[slot] = (byte) ((rotations[slot] + 1) & 7);
        changedAndSync();
        return true;
    }

    public final boolean removeItem(int slot, boolean drop) {
        if (getItem(slot).isEmpty() || level == null || level.isClientSide()) return false;
        removeSlot(slot, getBlockState(), drop);
        changedAndSync();
        return true;
    }

    protected final void removeSlot(int slot, BlockState previous, boolean drop) {
        var removed = items[slot];
        items[slot] = ItemStack.EMPTY;
        rotations[slot] = 0;
        if (drop && !removed.isEmpty()) Block.popResource(level, worldPosition.relative(getSlotFacing(previous, slot)), removed);
    }

    @Override
    public final void clearContent() {
        Arrays.fill(items, ItemStack.EMPTY);
        Arrays.fill(rotations, (byte) 0);
        changedAndSync();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState oldState) {
        super.preRemoveSideEffects(pos, oldState);
        if (level == null || level.isClientSide()) return;
        for (int i = 0; i < slotCount(); ++i) removeSlot(i, oldState, true);
    }

    protected final void changedAndSync() {
        setChanged();
        if (level != null && !level.isClientSide()) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    @Override
    public void loadAdditional(ValueInput data) {
        super.loadAdditional(data);
        Arrays.fill(items, ItemStack.EMPTY);
        Arrays.fill(rotations, (byte) 0);
        // Do not re-apply today's whitelist to saved contents: packs/config can change while a wall is loaded.
        for (var entry : data.childrenListOrEmpty("Items")) {
            int slot = entry.getByteOr("Slot", (byte) -1);
            if (slot < 0 || slot >= slotCount() || !items[slot].isEmpty()) continue;
            entry.read("Item", ItemStack.CODEC).ifPresent(stack -> items[slot] = stack.copyWithCount(1));
        }
        // Loader port: FabricValueInput.getOptionalByteArray("Rotations") has no NeoForge
        // ValueInput equivalent - rotations load from a String, one digit per slot.
        String digits = data.getStringOr("Rotations", "");
        for (int i = 0; i < Math.min(digits.length(), slotCount()); ++i) {
            rotations[i] = (byte) ((digits.charAt(i) - '0') & 7);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput data) {
        super.saveAdditional(data);
        var list = data.childrenList("Items");
        for (int i = 0; i < slotCount(); ++i) {
            if (items[i].isEmpty()) continue;
            var entry = list.addChild();
            entry.putByte("Slot", (byte) i);
            entry.store("Item", ItemStack.CODEC, items[i]);
        }
        StringBuilder digits = new StringBuilder(slotCount());
        for (byte rotation : rotations) digits.append((char) ('0' + (rotation & 7)));
        data.putString("Rotations", digits.toString());
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
