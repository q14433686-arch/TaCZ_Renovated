package com.tacz.guns.api.item.ammo;

import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAmmoBox;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import net.neoforged.neoforge.items.wrapper.EmptyItemHandler;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.concurrent.CopyOnWriteArrayList;

public final class AmmoSourceRegistry {
    /**
     * 1.2.0 custom ammo source providers. The sister line uses a Fabric array-backed event
     * ({@code AmmoSourceRegistry.EVENT} + {@code EventFactory.createArrayBacked}); this line has
     * no equivalent event, so an explicit registry carries the same contract: providers are
     * consulted in registration order and the first non-null source wins. No provider is
     * registered by this mod, so the default behaviour is unchanged.
     */
    private static final List<AmmoSourceProvider> PROVIDERS = new CopyOnWriteArrayList<>();

    public static void register(AmmoSourceProvider provider) {
        PROVIDERS.add(Objects.requireNonNull(provider, "provider"));
    }

    public static void unregister(AmmoSourceProvider provider) {
        PROVIDERS.remove(provider);
    }

    @Nullable
    public static AmmoSource findAmmoSource(LivingEntity shooter, ItemStack gunItem) {
        for (AmmoSourceProvider provider : PROVIDERS) {
            AmmoSource source = provider.findAmmoSource(shooter, gunItem);
            if (source != null) {
                return source;
            }
        }
        return null;
    }

    private static final AmmoSource ENTITY_INVENTORY = new AmmoSource() {
        @Override
        public boolean hasAmmo(LivingEntity shooter, ItemStack gunItem) {
            return AmmoSourceRegistry.hasAmmo(handler(shooter), gunItem);
        }

        @Override
        public int consumeAmmo(LivingEntity shooter, ItemStack gunItem, int requestedAmount) {
            return AmmoSourceRegistry.consumeAmmo(handler(shooter), gunItem, requestedAmount);
        }
    };

    private AmmoSourceRegistry() {
    }

    private static IItemHandler handler(LivingEntity shooter) {
        if (shooter instanceof Player player) {
            return new InvWrapper(player.getInventory());
        }
        return EmptyItemHandler.INSTANCE;
    }

    /**
     * The default entity inventory for quick-unload settlement: the player's inventory on this
     * line (non-player entities have no item handler here). {@code null} means no inventory.
     */
    @Nullable
    public static IItemHandler defaultItemHandler(LivingEntity shooter) {
        if (shooter instanceof Player player) {
            return new InvWrapper(player.getInventory());
        }
        return null;
    }

    public static AmmoSource getAmmoSource(LivingEntity shooter, ItemStack gunItem) {
        AmmoSource source = findAmmoSource(shooter, gunItem);
        return source != null ? source : ENTITY_INVENTORY;
    }

    /** Empty only for the standard inventory; a custom source accepting zero is not a fallback. */
    public static OptionalInt returnToCustomSource(LivingEntity shooter, ItemStack gun, int offered) {
        var source = findAmmoSource(shooter, gun);
        if (source == null) return OptionalInt.empty();
        int accepted = offered <= 0 ? 0 : Math.max(0, Math.min(offered, source.returnAmmo(shooter, gun, offered)));
        return OptionalInt.of(accepted);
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

    public static boolean hasAmmo(IItemHandler itemHandler, ItemStack gunItem) {
        for (int i = 0; i < itemHandler.getSlots(); i++) {
            ItemStack ammoStack = itemHandler.getStackInSlot(i);
            if (ammoStack.getItem() instanceof IAmmo ammo && ammo.isAmmoOfGun(gunItem, ammoStack)) {
                return true;
            }
            if (ammoStack.getItem() instanceof IAmmoBox ammoBox && ammoBox.isAmmoBoxOfGun(gunItem, ammoStack)) {
                return true;
            }
        }
        return false;
    }

    public static int consumeAmmo(IItemHandler itemHandler, ItemStack gunItem, int requestedAmount) {
        if (requestedAmount <= 0) {
            return 0;
        }
        int remaining = requestedAmount;
        for (int i = 0; i < itemHandler.getSlots(); i++) {
            ItemStack ammoStack = itemHandler.getStackInSlot(i);
            if (ammoStack.getItem() instanceof IAmmo ammo && ammo.isAmmoOfGun(gunItem, ammoStack)) {
                ItemStack extracted = itemHandler.extractItem(i, remaining, false);
                remaining -= extracted.getCount();
                if (remaining <= 0) {
                    break;
                }
            }
            if (ammoStack.getItem() instanceof IAmmoBox ammoBox && ammoBox.isAmmoBoxOfGun(gunItem, ammoStack)) {
                int boxAmmoCount = ammoBox.getAmmoCount(ammoStack);
                int extractCount = Math.min(boxAmmoCount, remaining);
                int remainCount = boxAmmoCount - extractCount;
                ammoBox.setAmmoCount(ammoStack, remainCount);
                if (remainCount <= 0) {
                    ammoBox.setAmmoId(ammoStack, DefaultAssets.EMPTY_AMMO_ID);
                }
                remaining -= extractCount;
                if (remaining <= 0) {
                    break;
                }
            }
        }
        return requestedAmount - remaining;
    }
}
