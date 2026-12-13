package com.tacz.guns.api.item.builder;

import com.google.common.collect.Maps;
import com.tacz.guns.GunMod;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IAttachment;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.attachment.AttachmentType;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.api.item.gun.FireMode;
import com.tacz.guns.api.item.gun.GunItemManager;
import com.tacz.guns.init.ModItems;
import com.tacz.guns.util.DefaultGunAttachments;
import com.tacz.guns.util.VirtualOemAttachment;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.EnumMap;

public final class GunItemBuilder {
    private int count = 1;
    private int ammoCount = 0;
    private boolean heatData = false;
    private Identifier gunId;
    private FireMode fireMode = FireMode.UNKNOWN;
    private boolean bulletInBarrel = false;
    private boolean usePackDefaults;
    private EnumMap<AttachmentType, Identifier> virtualAttachments = Maps.newEnumMap(AttachmentType.class);
    private EnumMap<AttachmentType, Identifier> attachments = Maps.newEnumMap(AttachmentType.class);

    private GunItemBuilder() {
    }

    public static GunItemBuilder create() {
        return new GunItemBuilder();
    }

    public GunItemBuilder setCount(int count) {
        this.count = Math.max(count, 1);
        return this;
    }

    public GunItemBuilder setAmmoCount(int count) {
        this.ammoCount = Math.max(count, 0);
        return this;
    }

    public GunItemBuilder setId(Identifier id) {
        this.gunId = id;
        return this;
    }

    public GunItemBuilder setFireMode(FireMode fireMode) {
        this.fireMode = fireMode;
        return this;
    }

    public GunItemBuilder setAmmoInBarrel(boolean ammoInBarrel) {
        this.bulletInBarrel = ammoInBarrel;
        return this;
    }

    public GunItemBuilder putAttachment(AttachmentType type, Identifier attachmentId) {
        this.attachments.put(type, attachmentId);
        return this;
    }

    public GunItemBuilder putAllAttachment(EnumMap<AttachmentType, Identifier> attachments) {
        this.attachments = attachments;
        return this;
    }

    /** Opt in to pack defaults at build time; existing callers keep their previous behavior. */
    public GunItemBuilder withDefaultAttachments() {
        this.usePackDefaults = true;
        return this;
    }

    /** Explicit virtual choices override pack defaults but must still be declared by the gun. */
    public GunItemBuilder putAllVirtualAttachment(EnumMap<AttachmentType, Identifier> attachments) {
        this.virtualAttachments = new EnumMap<>(attachments);
        return this;
    }

    public GunItemBuilder setHeatData(boolean heatData) {
        this.heatData = heatData;
        return this;
    }

    /**
     * 强行以默认的枪支 Item 构建，不要求枪械 index 存在。<br/>
     * 可能会返回功能不完整的物品；显式请求的虚拟配件仍要求有效 index 和允许规则。
     */
    public ItemStack forceBuild() {
        ItemStack gun = new ItemStack(ModItems.MODERN_KINETIC_GUN.get(), this.count);
        if (gun.getItem() instanceof IGun iGun) {
            iGun.setGunId(gun, this.gunId);
            iGun.setFireMode(gun, this.fireMode);
            iGun.setCurrentAmmoCount(gun, this.ammoCount);
            iGun.setBulletInBarrel(gun, this.bulletInBarrel);
            if (heatData) iGun.setHeatAmount(gun, 0f);
            gun = installAttachments(gun, iGun);
        }
        return gun;
    }

    public ItemStack build() {
        String itemType = TimelessAPI.getCommonGunIndex(gunId).map(index -> index.getPojo().getItemType()).orElse(null);
        if (itemType == null) {
            return ItemStack.EMPTY;
        }

        AbstractGunItem gunItemRegistryObject = GunItemManager.getGunItemRegistryObject(itemType);
        if (gunItemRegistryObject == null) {
            return ItemStack.EMPTY;
        }

        ItemStack gun = new ItemStack(gunItemRegistryObject, this.count);
        if (gun.getItem() instanceof IGun iGun) {
            iGun.setGunId(gun, this.gunId);
            iGun.setFireMode(gun, this.fireMode);
            iGun.setCurrentAmmoCount(gun, this.ammoCount);
            iGun.setBulletInBarrel(gun, this.bulletInBarrel);
            gun = installAttachments(gun, iGun);
        }
        return gun;
    }

    private ItemStack installAttachments(ItemStack gun, IGun iGun) {
        EnumMap<AttachmentType, Identifier> defaults = usePackDefaults
                ? DefaultGunAttachments.defaults(gunId) : new EnumMap<>(AttachmentType.class);
        defaults.putAll(virtualAttachments);
        for (var entry : defaults.entrySet()) {
            AttachmentType type = entry.getKey();
            Identifier id = entry.getValue();
            if (attachments.containsKey(type) || !VirtualOemAttachment.isAllowedVirtualOem(gunId, id, type)) {
                continue;
            }
            // All addon callbacks operate on a candidate. A mutating or throwing predicate
            // must not leak changes into the gun returned to the caller.
            try {
                ItemStack candidate = gun.copy();
                if (!iGun.allowAttachmentType(candidate, type)
                        || !iGun.getAttachment(candidate, type).isEmpty()
                        || !ItemStack.matches(gun, candidate)) continue;
                ItemStack part = AttachmentItemBuilder.create().setId(id).build();
                IAttachment attachment = IAttachment.getIAttachmentOrNull(part);
                if (part.isEmpty() || attachment == null || attachment.getType(part) != type
                        || !id.equals(attachment.getAttachmentId(part))) continue;
                VirtualOemAttachment.mark(part);
                if (!VirtualOemAttachment.isMarked(part)
                        || !iGun.allowAttachment(candidate, part.copy())
                        || !ItemStack.matches(gun, candidate)) continue;

                // An addon which strips the marker or refuses the install must not turn a
                // free default into an unmarked physical item. Only publish a verified copy.
                iGun.installAttachment(candidate, part.copy());
                ItemStack installed = iGun.getAttachment(candidate, type);
                if (candidate.getItem() == gun.getItem() && candidate.getCount() == gun.getCount()
                        && VirtualOemAttachment.isMarked(installed) && ItemStack.matches(part, installed)) {
                    gun = candidate;
                }
            } catch (RuntimeException e) {
                GunMod.LOGGER.warn("Could not install virtual default {} for gun {}", id, gunId, e);
            }
        }
        for (var entry : attachments.entrySet()) {
            ItemStack part = AttachmentItemBuilder.create().setId(entry.getValue()).build();
            iGun.installAttachment(gun, part);
        }
        return gun;
    }
}
