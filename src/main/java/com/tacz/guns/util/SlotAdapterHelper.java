package com.tacz.guns.util;

import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.resource.CommonAssetsManager;
import com.tacz.guns.resource.ICommonResourceProvider;
import com.tacz.guns.resource.index.CommonSlotAdapterIndex;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Slot adapters stored on the holder stack.
 *
 * <p>The selection lives in custom data as {@code SlotAdapters.<TYPE> = <adapter id>}. Every
 * read re-validates against the currently synced indexes, so a selection left behind by an
 * older or removed pack cannot keep a slot open: {@link #getSelectedAvailableSlotAdapter}
 * returns null as soon as the adapter is no longer offered for that gun and slot.</p>
 *
 * <p>Semantics follow the fixed 1.2 donor: only allow-tag entries under {@code adapter/} can
 * act as adapters, and a <b>selected</b> adapter replaces the gun's own allow decision for that
 * slot (it is not a union) — so clearing an adapter is only permitted while the mounted part is
 * still directly allowed. Malformed identifiers are ignored instead of throwing.</p>
 */
public final class SlotAdapterHelper {
    private static final String SLOT_ADAPTERS_TAG = "SlotAdapters";
    private static final String TAG_PREFIX = "#";
    private static final String ADAPTER_TAG_PATH_PREFIX = "adapter/";

    private SlotAdapterHelper() {
    }

    public static void setSlotAdapter(ItemStack holder, AttachmentType type, Identifier adapterId) {
        if (holder == null || holder.isEmpty() || type == null || adapterId == null) {
            return;
        }
        ItemNbtUtils.updateTag(holder, root -> {
            CompoundTag adapters = root.getCompoundOrEmpty(SLOT_ADAPTERS_TAG);
            adapters.putString(slotKey(type), adapterId.toString());
            root.put(SLOT_ADAPTERS_TAG, adapters);
        });
    }

    @Nullable
    public static Identifier getSlotAdapter(ItemStack holder, AttachmentType type) {
        if (holder == null || holder.isEmpty() || type == null) {
            return null;
        }
        return ItemNbtUtils.getTag(holder).getCompound(SLOT_ADAPTERS_TAG)
                .flatMap(tag -> tag.getString(slotKey(type)))
                .flatMap(text -> java.util.Optional.ofNullable(Identifier.tryParse(text)))
                .orElse(null);
    }

    public static void removeSlotAdapter(ItemStack holder, AttachmentType type) {
        if (holder == null || holder.isEmpty() || type == null) {
            return;
        }
        ItemNbtUtils.updateTag(holder, root -> root.getCompound(SLOT_ADAPTERS_TAG).ifPresent(adapters -> {
            adapters.remove(slotKey(type));
            if (adapters.isEmpty()) {
                root.remove(SLOT_ADAPTERS_TAG);
            } else {
                root.put(SLOT_ADAPTERS_TAG, adapters);
            }
        }));
    }

    /** The gun's own allow-tags decide what may be mounted without an adapter. */
    public static boolean allowsDirectAttachment(ItemStack gun, Identifier attachmentId) {
        Identifier hostGunId = getHostGunId(gun);
        return hostGunId != null && attachmentId != null
                && AllowAttachmentTagMatcher.match(hostGunId, attachmentId);
    }

    /**
     * Adapters offered for this gun and slot. Only tags listed in the gun's allow list whose
     * path starts with {@code adapter/} are expanded, so ordinary attachment tags cannot act
     * as adapters by accident.
     */
    public static List<Map.Entry<Identifier, CommonSlotAdapterIndex>> getAvailableSlotAdapters(ItemStack gun, AttachmentType attachmentType) {
        Identifier hostGunId = getHostGunId(gun);
        if (hostGunId == null || attachmentType == null || attachmentType == AttachmentType.NONE) {
            return List.of();
        }
        ICommonResourceProvider provider = CommonAssetsManager.get();
        Set<String> allowList = provider.getAllowAttachmentTags(hostGunId);
        if (allowList == null || allowList.isEmpty()) {
            return List.of();
        }

        Map<Identifier, CommonSlotAdapterIndex> candidates = new LinkedHashMap<>();
        Set<String> roots = new LinkedHashSet<>();
        for (String value : allowList) {
            Identifier tagId = parseTag(value);
            if (tagId != null && tagId.getPath().startsWith(ADAPTER_TAG_PATH_PREFIX)) {
                roots.add(value);
            }
        }
        for (Identifier candidate : AllowAttachmentTagMatcher.expand(roots, null, provider::getAttachmentTags)) {
            CommonSlotAdapterIndex index = provider.getSlotAdapterIndex(candidate);
            if (index != null && index.getSlot() == attachmentType) {
                candidates.put(candidate, index);
            }
        }
        List<Map.Entry<Identifier, CommonSlotAdapterIndex>> entries = new ArrayList<>(candidates.entrySet());
        entries.sort(Comparator.comparingInt(entry -> entry.getValue().getSort()));
        return List.copyOf(entries);
    }

    public static boolean isSlotAdapterAvailable(ItemStack gun, AttachmentType attachmentType, Identifier adapterId) {
        if (adapterId == null) {
            return false;
        }
        return getAvailableSlotAdapters(gun, attachmentType).stream().anyMatch(entry -> entry.getKey().equals(adapterId));
    }

    @Nullable
    public static Identifier getSelectedAvailableSlotAdapter(ItemStack gun, AttachmentType attachmentType) {
        if (CommonAssetsManager.get().getAllSlotAdapters().isEmpty()) {
            return null;
        }
        Identifier selected = getSlotAdapter(gun, attachmentType);
        if (selected == null) {
            return null;
        }
        return isSlotAdapterAvailable(gun, attachmentType, selected) ? selected : null;
    }

    /**
     * The selected adapter, while it is still offered, decides the slot on its own.
     *
     * <p>This mirrors the donor: an adapter is a deliberate override of that slot's allow list,
     * not a union with it. With no (or a no-longer-offered) adapter the gun's own allow tags
     * apply, so stale data degrades to the plain rule instead of widening the slot.</p>
     */
    public static boolean allowsAttachment(ItemStack gun, AttachmentType attachmentType, Identifier attachmentId) {
        if (attachmentType == null || attachmentType == AttachmentType.NONE || attachmentId == null) {
            return false;
        }
        Identifier selected = getSelectedAvailableSlotAdapter(gun, attachmentType);
        if (selected == null) {
            return allowsDirectAttachment(gun, attachmentId);
        }
        CommonSlotAdapterIndex index = CommonAssetsManager.get().getSlotAdapterIndex(selected);
        return index != null && index.allowsAttachment(attachmentId);
    }

    @Nullable
    public static Identifier getEffectiveSlotAdapter(ItemStack gun, AttachmentType attachmentType, Identifier attachmentId) {
        Identifier selected = getSelectedAvailableSlotAdapter(gun, attachmentType);
        if (selected == null || attachmentId == null) {
            return null;
        }
        CommonSlotAdapterIndex index = CommonAssetsManager.get().getSlotAdapterIndex(selected);
        return index != null && index.allowsAttachment(attachmentId) ? selected : null;
    }

    public static boolean allowsSlotAdapters(ItemStack holder) {
        return getHostGunId(holder) != null;
    }

    @Nullable
    private static Identifier parseTag(String value) {
        if (value == null || !value.startsWith(TAG_PREFIX)) {
            return null;
        }
        return Identifier.tryParse(value.substring(TAG_PREFIX.length()));
    }

    private static String slotKey(AttachmentType type) {
        return type.name();
    }

    @Nullable
    private static Identifier getHostGunId(ItemStack holder) {
        IGun gun = IGun.getIGunOrNull(holder);
        return gun == null ? null : gun.getGunId(holder);
    }
}
