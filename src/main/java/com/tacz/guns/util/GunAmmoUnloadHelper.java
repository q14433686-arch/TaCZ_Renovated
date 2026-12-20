package com.tacz.guns.util;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.item.ammo.AmmoSourceRegistry;
import com.tacz.guns.api.item.builder.AmmoItemBuilder;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.config.sync.SyncConfig;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.tacz.guns.resource.pojo.data.gun.FeedType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/** Authoritative quick-unload settlement; refitting magazines keeps its separate legacy rules. */
public final class GunAmmoUnloadHelper {
    private static final int MAX_LOOSE_STACKS = 256;
    private static final ThreadLocal<Set<ItemStack>> ACTIVE =
            ThreadLocal.withInitial(() -> Collections.newSetFromMap(new IdentityHashMap<>()));

    private GunAmmoUnloadHelper() {
    }

    /**
     * Unload up to {@code amount} magazine rounds (-1 means all), optionally followed
     * by the chambered round. Returns the number actually settled. Unaccepted rounds
     * remain loaded. Addon source callbacks must not mutate the gun or recursively settle it.
     */
    public static int unloadAmmo(LivingEntity shooter, ItemStack gun, AbstractGunItem item, CommonGunIndex index,
                                 boolean chamber, int amount) {
        if (!(shooter.level() instanceof ServerLevel level) || level.isClientSide() || amount < -1
                || item.useInventoryAmmo(gun)) {
            return 0;
        }
        var reload = index.getGunData().getReloadData();
        // Direct inventory feeding has no magazine to settle. Infinite/fuel feeds are not
        // refused below: like the sister line, their rounds are discarded (no physical item
        // is minted and no reserve is credited), which also matches dropAllAmmo's legacy
        // zeroing rule for attachment changes.
        if (reload.getType() == FeedType.INVENTORY) {
            return 0;
        }
        Set<ItemStack> active = ACTIVE.get();
        if (!active.add(gun)) {
            return 0;
        }
        try {
            int current = Math.max(0, item.getCurrentAmmoCount(gun));
            int magazine = amount == -1 ? current : Math.min(amount, current);
            boolean chambered = chamber && index.getGunData().getBolt() != Bolt.OPEN_BOLT
                    && item.hasBulletInBarrel(gun);
            int offered = (int) Math.min(Integer.MAX_VALUE, (long) magazine + (chambered ? 1L : 0L));
            if (offered == 0) {
                return 0;
            }
            Settlement settlement = new Settlement(item, gun, current, magazine, chambered);

            // Creative/other exempt operators did not require physical ammunition; infinite
            // and fuel feeds likewise settle by discarding instead of minting physical ammo.
            if (!IGunOperator.fromLivingEntity(shooter).needCheckAmmo()
                    || reload.isInfinite() || reload.getType() == FeedType.FUEL) {
                settlement.accept(offered);
                return settlement.total;
            }
            if (item.useDummyAmmo(gun)) {
                int reserve = item.getDummyAmmoAmount(gun);
                long limit = item.hasMaxDummyAmmo(gun) ? item.getMaxDummyAmmoAmount(gun) : Integer.MAX_VALUE;
                if (reserve < 0 || limit < 0) {
                    return 0;
                }
                int accepted = (int) Math.min(offered, Math.max(0L, limit - reserve));
                if (accepted > 0) {
                    item.setDummyAmmoAmount(gun, reserve + accepted);
                    settlement.accept(accepted);
                }
                return settlement.total;
            }

            // A selected addon source owns the refund even when it refuses all rounds.
            var custom = AmmoSourceRegistry.returnToCustomSource(shooter, gun, offered);
            if (custom.isPresent()) {
                settlement.accept(custom.getAsInt());
                return settlement.total;
            }

            var ammoId = index.getGunData().getAmmoId();
            var definition = TimelessAPI.getCommonAmmoIndex(ammoId).orElse(null);
            if (definition == null) {
                return 0;
            }
            ItemStack template = AmmoItemBuilder.create().setId(ammoId).build();
            int chunk = Math.min(template.getMaxStackSize(), definition.getStackSize());
            if (template.isEmpty() || chunk <= 0) {
                return 0;
            }
            // A malformed count must not spawn an unbounded number of stacks/entities.
            offered = (int) Math.min(offered, (long) chunk * MAX_LOOSE_STACKS);
            Player player = shooter instanceof Player p ? p : null;
            if (player != null) {
                // 26.2 的库存走 ResourceHandler：VanillaContainerWrapper.of 给出与
                // InvWrapper 同序的玩家背包视图（0..40 槽一一对应），弹药盒的整格
                // 替换仍由 AmmoSourceRegistry 的受体契约把关。
                var inventory = VanillaContainerWrapper.of(player.getInventory());
                for (int slot = 0; slot < inventory.size() && settlement.total < offered; slot++) {
                    int accepted = AmmoSourceRegistry.returnAmmoToBox(inventory, player, slot, ammoId,
                            definition.getStackSize(), SyncConfig.AMMO_BOX_STACK_SIZE.get(), offered - settlement.total);
                    settlement.accept(accepted);
                }
            }
            while (settlement.total < offered) {
                int count = Math.min(chunk, offered - settlement.total);
                ItemStack remainder = template.copyWithCount(count);
                if (player != null) {
                    // Inventory#add mutates the argument to the uninserted remainder.
                    player.getInventory().add(remainder);
                    settlement.accept(count - Math.min(count, Math.max(0, remainder.getCount())));
                }
                if (!remainder.isEmpty()) {
                    // Entity#spawnAtLocation returns an entity even when addFreshEntity failed.
                    // Only debit the gun once the server level actually accepted the entity.
                    ItemEntity dropped = new ItemEntity(level, shooter.getX(), shooter.getY() + 0.5, shooter.getZ(), remainder.copy());
                    dropped.setDefaultPickUpDelay();
                    if (!level.addFreshEntity(dropped)) {
                        break;
                    }
                    settlement.accept(remainder.getCount());
                }
            }
            return settlement.total;
        } finally {
            active.remove(gun);
            if (active.isEmpty()) {
                ACTIVE.remove();
            }
        }
    }

    /** Debit each successful destination before attempting another potentially failing step. */
    private static final class Settlement {
        private final AbstractGunItem item;
        private final ItemStack gun;
        private int current;
        private int magazine;
        private boolean chamber;
        private int total;

        private Settlement(AbstractGunItem item, ItemStack gun, int current, int magazine, boolean chamber) {
            this.item = item;
            this.gun = gun;
            this.current = current;
            this.magazine = magazine;
            this.chamber = chamber;
        }

        private void accept(int count) {
            if (count <= 0) {
                return;
            }
            int fromMagazine = Math.min(magazine, count);
            if (fromMagazine > 0) {
                current -= fromMagazine;
                magazine -= fromMagazine;
                item.setCurrentAmmoCount(gun, current);
            }
            if (count > fromMagazine && chamber) {
                item.setBulletInBarrel(gun, false);
                chamber = false;
            }
            total += count;
        }
    }
}
