package com.tacz.guns.api.item.ammo;

import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAmmoBox;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.EmptyResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;

public final class AmmoSourceRegistry {
    private static final AmmoSource ENTITY_INVENTORY = new AmmoSource() {
        @Override
        public boolean hasAmmo(LivingEntity shooter, ItemStack gunItem) {
            return AmmoSourceRegistry.hasAmmo(inventoryFor(shooter), gunItem);
        }

        @Override
        public int consumeAmmo(LivingEntity shooter, ItemStack gunItem, int requestedAmount) {
            return AmmoSourceRegistry.consumeAmmo(inventoryFor(shooter), gunItem, requestedAmount);
        }
    };

    /**
     * 1.2.0：自定义弹源提供者。姊妹线用 Fabric 的数组事件（{@code AmmoSourceRegistry.EVENT} +
     * {@code EventFactory.createArrayBacked}）；本线没有对应物，改为显式注册表，语义相同：
     * 按注册顺序询问，第一个返回非 null 的来源胜出。仓内当前没有注册者，行为与 1.1.8 一致。
     */
    private static final java.util.List<AmmoSourceProvider> PROVIDERS = new java.util.concurrent.CopyOnWriteArrayList<>();

    public static void register(AmmoSourceProvider provider) {
        PROVIDERS.add(java.util.Objects.requireNonNull(provider, "provider"));
    }

    public static void unregister(AmmoSourceProvider provider) {
        PROVIDERS.remove(provider);
    }

    @javax.annotation.Nullable
    public static AmmoSource findAmmoSource(LivingEntity shooter, ItemStack gunItem) {
        for (AmmoSourceProvider provider : PROVIDERS) {
            AmmoSource source = provider.findAmmoSource(shooter, gunItem);
            if (source != null) {
                return source;
            }
        }
        return null;
    }

    /** Empty only for the standard inventory; a custom source accepting zero is not a fallback. */
    public static java.util.OptionalInt returnToCustomSource(LivingEntity shooter, ItemStack gun, int offered) {
        var source = findAmmoSource(shooter, gun);
        if (source == null) return java.util.OptionalInt.empty();
        int accepted = offered <= 0 ? 0 : Math.max(0, Math.min(offered, source.returnAmmo(shooter, gun, offered)));
        return java.util.OptionalInt.of(accepted);
    }

    private AmmoSourceRegistry() {
    }

    /** Default inventory when no custom ammo source owns this entity. NeoForge 26.3.x source
     * registers an entity equipment fallback (horses use their inventory); its slot validity
     * rules differ from the sister's permissive equipment wrapper. Missing capability is empty. */
    public static ResourceHandler<ItemResource> inventoryFor(LivingEntity shooter) {
        if (shooter instanceof Player player) {
            return VanillaContainerWrapper.of(player.getInventory());
        }
        ResourceHandler<ItemResource> inventory = shooter.getCapability(Capabilities.Item.ENTITY);
        return inventory != null ? inventory : EmptyResourceHandler.instance();
    }

    public static AmmoSource getAmmoSource(LivingEntity shooter, ItemStack gunItem) {
        AmmoSource source = findAmmoSource(shooter, gunItem);
        return source != null ? source : ENTITY_INVENTORY;
    }

    public static boolean hasAmmo(LivingEntity shooter, ItemStack gunItem) {
        return getAmmoSource(shooter, gunItem).hasAmmo(shooter, gunItem);
    }

    public static int consumeAmmo(LivingEntity shooter, ItemStack gunItem, int requestedAmount) {
        if (requestedAmount <= 0) {
            return 0;
        }
        int consumed = getAmmoSource(shooter, gunItem).consumeAmmo(shooter, gunItem, requestedAmount);
        return Math.max(0, Math.min(consumed, requestedAmount));
    }

    public static boolean hasAmmo(ResourceHandler<ItemResource> itemHandler, ItemStack gunItem) {
        for (int i = 0; i < itemHandler.size(); i++) {
            ItemStack ammoStack = ItemUtil.getStack(itemHandler, i);
            if (ammoStack.getItem() instanceof IAmmo ammo && ammo.isAmmoOfGun(gunItem, ammoStack)) {
                return true;
            }
            if (ammoStack.getItem() instanceof IAmmoBox ammoBox && ammoBox.isAmmoBoxOfGun(gunItem, ammoStack)) {
                return true;
            }
        }
        return false;
    }

    public static int consumeAmmo(ResourceHandler<ItemResource> itemHandler, ItemStack gunItem, int requestedAmount) {
        if (requestedAmount <= 0) {
            return 0;
        }

        int remaining = requestedAmount;
        try (Transaction transaction = Transaction.openRoot()) {
            for (int i = 0; i < itemHandler.size(); i++) {
                ItemResource resource = itemHandler.getResource(i);
                if (resource.isEmpty()) {
                    continue;
                }

                ItemStack ammoStack = ItemUtil.getStack(itemHandler, i);
                if (ammoStack.getItem() instanceof IAmmo ammo && ammo.isAmmoOfGun(gunItem, ammoStack)) {
                    remaining -= itemHandler.extract(i, resource, remaining, transaction);
                    if (remaining <= 0) {
                        break;
                    }
                }
                if (ammoStack.getItem() instanceof IAmmoBox ammoBox && ammoBox.isAmmoBoxOfGun(gunItem, ammoStack)) {
                    // Infinite boxes do not need a component rewrite. In particular, an entity
                    // equipment handler may allow extraction but reject reinsertion into a slot.
                    if (ammoBox.isCreative(ammoStack) || ammoBox.isAllTypeCreative(ammoStack)) {
                        remaining = 0;
                        break;
                    }
                    int boxAmmoCount = ammoBox.getAmmoCount(ammoStack);
                    int extractCount = Math.min(boxAmmoCount, remaining);
                    if (extractCount <= 0) {
                        continue;
                    }

                    // Boxes are unstackable: rewriting a malformed multi-box slot would
                    // subtract from every box while crediting only one box's ammunition.
                    if (itemHandler.getAmountAsLong(i) != 1) continue;
                    int stackCount = 1;
                    int remainCount = boxAmmoCount - extractCount;
                    ammoBox.setAmmoCount(ammoStack, remainCount);
                    if (remainCount <= 0) {
                        ammoBox.setAmmoId(ammoStack, DefaultAssets.EMPTY_AMMO_ID);
                    }

                    // Isolate this replacement: a slot that rejects the modified box must not
                    // undo earlier loose-ammo extraction or block later usable inventory slots.
                    try (Transaction replacement = Transaction.open(transaction)) {
                        int removed = itemHandler.extract(i, resource, stackCount, replacement);
                        int restored = removed == stackCount
                                ? itemHandler.insert(i, ItemResource.of(ammoStack), stackCount, replacement)
                                : 0;
                        if (restored != stackCount) continue; // roll back just this box
                        replacement.commit();
                    }

                    remaining -= extractCount;
                    if (remaining <= 0) {
                        break;
                    }
                }
            }
            transaction.commit();
        }
        return requestedAmount - remaining;
    }
}
