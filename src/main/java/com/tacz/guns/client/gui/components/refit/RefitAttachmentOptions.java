package com.tacz.guns.client.gui.components.refit;

import com.tacz.guns.GunMod;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IAttachment;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.builder.AttachmentItemBuilder;
import com.tacz.guns.resource.index.CommonAttachmentIndex;
import com.tacz.guns.util.VirtualOemAttachment;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Builds the refit list without trusting a preview item as an installable server item. */
public final class RefitAttachmentOptions {
    private RefitAttachmentOptions() { }

    /** An inventory slot is physical; a negative slot and non-null ID are a virtual preview. */
    public record Entry(int slot, ItemStack stack, Identifier virtualId) {
        public boolean isVirtual() { return virtualId != null; }
    }
    public record Page(int index, int last, List<Entry> entries) { }
    private record Choice(Identifier id, int sort) { }

    public static List<Entry> collect(Inventory inventory, ItemStack gunItem, AttachmentType type, boolean virtualChannel) {
        IGun gun = IGun.getIGunOrNull(gunItem);
        if (gun == null || type == null || type == AttachmentType.NONE) return List.of();
        List<Entry> physical = new ArrayList<>();
        Set<Identifier> owned = new HashSet<>();
        // Snapshot before any addon predicate runs: a predicate that rewrites the live stack
        // must not silently change what the screen offers.
        ItemStack snapshot = gunItem.copy();
        // Preserve the existing physical-item checks and ordering, including multiple stacks
        // of the same ID. Those entries continue to use the original refit payload.
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            IAttachment part = IAttachment.getIAttachmentOrNull(stack);
            if (part == null || part.getType(stack) != type) continue;
            if (gun.allowAttachment(gunItem, stack)) {
                physical.add(new Entry(i, stack, null));
                Identifier ownedId = part.getAttachmentId(stack);
                if (ownedId != null) owned.add(ownedId);
            }
        }
        if (!virtualChannel || gunItem.getCount() != 1 || !ItemStack.matches(gunItem, snapshot)) {
            return builtinFirst(physical);
        }

        List<Entry> virtual = new ArrayList<>();
        try {
            ItemStack probe = snapshot.copy();
            Identifier gunId = gun.getGunId(probe);
            if (gunId == null || gun.hasAttachmentLock(probe) || !gun.allowAttachmentType(probe, type)) {
                return builtinFirst(physical);
            }
            // The mounted part, its fallback preview and anything already carried as a real
            // stack are not offered again; the physical stack keeps its existing payload.
            ItemStack mounted = gun.getAttachment(probe, type);
            IAttachment mountedPart = IAttachment.getIAttachmentOrNull(mounted);
            if (mountedPart != null) {
                Identifier mountedId = mountedPart.getAttachmentId(mounted);
                if (mountedId != null) owned.add(mountedId);
            }
            if (!ItemStack.matches(gunItem, probe)) return List.copyOf(physical);
            var index = TimelessAPI.getCommonGunIndex(gunId).orElse(null);
            if (index == null) return List.copyOf(physical);
            var options = index.getGunData().getBuiltInAttachmentOptions().get(type);
            if (options == null) return List.copyOf(physical);

            List<Choice> choices = new ArrayList<>();
            Set<Identifier> seen = new HashSet<>();
            for (Identifier id : options.getAttachments()) {
                if (id == null || !seen.add(id) || owned.contains(id)
                        || !VirtualOemAttachment.shouldShowIcon(gunId, id, type)) continue;
                CommonAttachmentIndex partIndex = TimelessAPI.getCommonAttachmentIndex(id).orElse(null);
                if (partIndex != null && partIndex.getType() == type) choices.add(new Choice(id, partIndex.getSort()));
            }
            choices.sort(Comparator.comparingInt(Choice::sort).thenComparing(choice -> choice.id().toString()));
            for (Choice choice : choices) {
                ItemStack part = AttachmentItemBuilder.create().setId(choice.id()).build();
                IAttachment attachment = IAttachment.getIAttachmentOrNull(part);
                if (part.getCount() != 1 || attachment == null || attachment.getType(part) != type
                        || !choice.id().equals(attachment.getAttachmentId(part))) continue;
                VirtualOemAttachment.mark(part);
                ItemStack candidate = gunItem.copy();
                if (VirtualOemAttachment.isMarked(part) && gun.allowAttachment(candidate, part.copy())
                        && ItemStack.matches(gunItem, candidate)) {
                    virtual.add(new Entry(-1, part, choice.id()));
                }
            }
        } catch (RuntimeException e) {
            // A third-party predicate or malformed option must not make the entire screen unusable.
            GunMod.LOGGER.warn("Cannot build virtual refit options", e);
            virtual.clear();
        }
        List<Entry> entries = new ArrayList<>(virtual);
        entries.addAll(physical);
        return builtinFirst(entries);
    }

    private static boolean isBuiltin(ItemStack stack) {
        return stack != null && stack.getItem() instanceof IAttachment part
                && VirtualOemAttachment.isBuiltinAttachment(part.getAttachmentId(stack));
    }

    private static List<Entry> builtinFirst(List<Entry> entries) {
        List<Entry> sorted = new ArrayList<>(entries);
        sorted.sort(Comparator.comparingInt(entry -> isBuiltin(entry.stack()) ? 0 : 1));
        return List.copyOf(sorted);
    }

    /**
     * Cheap client gate mirroring the server's own checks. The server still re-reads its
     * inventory, gun ID and pack data; a positive result here is never an authorization.
     */
    public static boolean canSend(Inventory inventory, int gunSlot, Identifier gunId, AttachmentType type) {
        if (inventory == null || gunId == null || type == null || type == AttachmentType.NONE) return false;
        if (gunSlot < 0 || gunSlot >= inventory.getContainerSize() || inventory.getSelectedSlot() != gunSlot) return false;
        ItemStack current = inventory.getItem(gunSlot);
        IGun gun = IGun.getIGunOrNull(current);
        if (gun == null || current.getCount() != 1 || !gunId.equals(gun.getGunId(current))
                || gun.hasAttachmentLock(current)) return false;
        ItemStack old = gun.getAttachment(current, type);
        return old != null && (old.isEmpty() || VirtualOemAttachment.isMarked(old) || inventory.getFreeSlot() >= 0);
    }

    /** True only when a selectable option would replace a physical part and no slot is free. */
    public static boolean blockedByFullInventory(Inventory inventory, int gunSlot, AttachmentType type) {
        if (inventory == null || type == null || gunSlot < 0 || gunSlot >= inventory.getContainerSize()) return false;
        IGun gun = IGun.getIGunOrNull(inventory.getItem(gunSlot));
        if (gun == null || gun.hasAttachmentLock(inventory.getItem(gunSlot))) return false;
        ItemStack old = gun.getAttachment(inventory.getItem(gunSlot), type);
        return old != null && !old.isEmpty() && !VirtualOemAttachment.isMarked(old) && inventory.getFreeSlot() < 0;
    }

    /** Clamp after inventory changes or slot switches so the last available page stays visible. */
    public static Page page(List<Entry> entries, int requested, int size) {
        if (size <= 0) throw new IllegalArgumentException("page size must be positive");
        int last = Math.max(0, entries.size() - 1) / size;
        int index = Math.max(0, Math.min(requested, last));
        int from = index * size;
        int to = from + Math.min(size, entries.size() - from);
        return new Page(index, last, List.copyOf(entries.subList(from, to)));
    }
}
