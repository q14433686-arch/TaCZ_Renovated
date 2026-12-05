package com.tacz.guns.util;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.item.IAmmoBox;
import com.tacz.guns.api.item.ammo.AmmoSourceRegistry;
import com.tacz.guns.api.item.builder.AmmoItemBuilder;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.config.sync.SyncConfig;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.tacz.guns.resource.pojo.data.gun.FeedType;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandlerUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.item.PlayerInventoryWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.function.Predicate;

/** Server-side settlement for quick unload and extended-magazine changes. */
public final class GunAmmoUnloadHelper {
    private GunAmmoUnloadHelper() {}

    public static int unloadAmmo(LivingEntity shooter, ItemStack gun, AbstractGunItem item, CommonGunIndex index,
                                 boolean chamber, int amount) {
        if (!(shooter.level() instanceof ServerLevel level) || amount < -1 || item.useInventoryAmmo(gun)) return 0;
        int current = Math.max(0, item.getCurrentAmmoCount(gun));
        int magazine = amount == -1 ? current : Math.min(amount, current);
        boolean chambered = chamber && index.getGunData().getBolt() != Bolt.OPEN_BOLT && item.hasBulletInBarrel(gun);
        long total = (long) magazine + (chambered ? 1 : 0);
        if (total <= 0 || total > Integer.MAX_VALUE) return 0;
        int accepted = (int) total;
        var reload = index.getGunData().getReloadData();
        boolean refund = IGunOperator.fromLivingEntity(shooter).needCheckAmmo() && !reload.isInfinite() && reload.getType() != FeedType.FUEL;
        if (refund && item.useDummyAmmo(gun)) {
            long limit = item.hasMaxDummyAmmo(gun) ? item.getMaxDummyAmmoAmount(gun) : Integer.MAX_VALUE;
            int reserve = item.getDummyAmmoAmount(gun);
            accepted = (int) Math.min(accepted, Math.max(0, limit - reserve));
            item.setDummyAmmoAmount(gun, reserve + accepted);
        } else if (refund) {
            // An external inventory may represent a non-item resource. Never convert its rejected refund into loose items.
            var custom = AmmoSourceRegistry.returnToCustomSource(shooter, gun, accepted);
            if (custom.isPresent()) {
                accepted = custom.getAsInt();
            } else {
                accepted = settlePhysical(level, shooter, index.getGunData().getAmmoId(), accepted, true);
            }
        }
        if (accepted > 0) {
            item.setCurrentAmmoCount(gun, current - Math.min(magazine, accepted));
            if (accepted > magazine && chambered) item.setBulletInBarrel(gun, false);
        }
        return accepted;
    }

    /**
     * Extended-magazine changes keep their separate legacy rules: only the magazine is
     * affected, creative players refill to the new capacity, and non-dummy refunds are
     * loose items (not custom sources or ammo boxes). A failed refund remains in the gun,
     * even if that temporarily exceeds its new capacity.
     */
    public static void unloadMagazineForAttachmentChange(Player player, ItemStack gun, AbstractGunItem item,
                                                          CommonGunIndex index) {
        if (item.useInventoryAmmo(gun)) return;
        int current = Math.max(0, item.getCurrentAmmoCount(gun));
        if (current == 0) return;
        boolean fuel = index.getGunData().getReloadData().getType() == FeedType.FUEL;
        if (item.useDummyAmmo(gun)) {
            if (fuel) {
                item.setCurrentAmmoCount(gun, 0);
            } else {
                int reserve = item.getDummyAmmoAmount(gun);
                long limit = item.hasMaxDummyAmmo(gun) ? item.getMaxDummyAmmoAmount(gun) : Integer.MAX_VALUE;
                int returned = (int) Math.min(current, Math.max(0L, limit - reserve));
                item.setDummyAmmoAmount(gun, reserve + returned);
                item.setCurrentAmmoCount(gun, current - returned);
            }
            return;
        }
        if (player.isCreative()) {
            item.setCurrentAmmoCount(gun, AttachmentDataUtils.getAmmoCountWithAttachment(gun, index.getGunData()));
            return;
        }
        if (fuel) {
            item.setCurrentAmmoCount(gun, 0);
            return;
        }
        if (player.level() instanceof ServerLevel level) {
            int returned = settlePhysical(level, player, index.getGunData().getAmmoId(), current, false);
            if (returned > 0) item.setCurrentAmmoCount(gun, current - returned);
        }
    }

    /** Debit only rounds inserted or successfully handed to the world as an item entity. */
    private static int settlePhysical(ServerLevel level, LivingEntity shooter, Identifier id, int amount, boolean fillBoxes) {
        var definition = TimelessAPI.getCommonAmmoIndex(id).orElse(null);
        if (definition == null) return 0;
        var ammo = AmmoItemBuilder.create().setId(id).build();
        int chunk = Math.min(ammo.getMaxStackSize(), definition.getStackSize());
        if (ammo.isEmpty() || chunk < 1) return 0;
        // Bound per-request entity/stack work even for malformed saved counts. Excess stays in the gun.
        int offered = (int) Math.min(amount, (long) chunk * 256);
        ResourceHandler<ItemResource> inventory = inventoryOf(shooter);
        int rest = fillBoxes ? fillMatchingBoxes(inventory, id, definition.getStackSize(), offered) : offered;
        return offered - rest + settleLooseStacks(inventory, ammo, chunk, rest,
                () -> { if (shooter instanceof Player player) playPickupSound(player); },
                stack -> spawnOverflow(level, shooter, stack));
    }

    /** The caller bounds {@code amount}; callbacks let us exercise rejection without a live world. */
    static int settleLooseStacks(ResourceHandler<ItemResource> inventory, ItemStack ammo, int chunk, int amount,
                                 Runnable onInsert, Predicate<ItemStack> spawnOverflow) {
        if (amount <= 0 || chunk <= 0 || ammo.isEmpty()) return 0;
        int accepted = 0;
        for (int rest = amount; rest > 0;) {
            int count = Math.min(rest, chunk);
            var stack = ammo.copyWithCount(count);
            int inserted = insertStacking(inventory, stack);
            int remaining = count - inserted;
            accepted += inserted;
            if (inserted > 0) onInsert.run();
            // A successful spawn transfers ownership of the offered count, even if an
            // entity-join listener mutates the stack. A rejection transfers nothing.
            if (remaining > 0 && spawnOverflow.test(stack.copyWithCount(remaining))) accepted += remaining;
            rest -= count;
        }
        return accepted;
    }

    private static boolean spawnOverflow(ServerLevel level, LivingEntity shooter, ItemStack stack) {
        // Mirror the sister's physical overflow rather than Player#drop, whose NeoForge toss
        // event can cancel after Inventory has discarded the stack.
        double y = shooter.getY() + (shooter instanceof Player ? 0.5D : 0.0D);
        ItemEntity dropped = new ItemEntity(level, shooter.getX(), y, shooter.getZ(), stack);
        if (shooter instanceof Player) {
            dropped.setPickUpDelay(40);
            dropped.setDeltaMovement(dropped.getDeltaMovement().multiply(0.0D, 1.0D, 0.0D));
        } else {
            dropped.setDefaultPickUpDelay();
        }
        return level.addFreshEntity(dropped);
    }

    /**
     * 姊妹线取 {@code shooter.tacz$getItemHandler(null)}（Fabric 能力）；本线按 NeoForge Transfer API 取：
     * 玩家用主背包槽（{@link PlayerInventoryWrapper#getMainSlots()}），其他生物查询
     * {@code Capabilities.Item.ENTITY}（26.3.x 源码含装备 fallback，但验证规则与姊妹线不同）；
     * 无能力时用空处理器，仅成功加入世界的剩余弹药才从枪中扣除。
     */
    private static ResourceHandler<ItemResource> inventoryOf(LivingEntity shooter) {
        if (shooter instanceof Player player) {
            return PlayerInventoryWrapper.of(player).getMainSlots();
        }
        return AmmoSourceRegistry.inventoryFor(shooter);
    }

    /** Preserve the sister's stacking-first behavior instead of filling earlier empty slots. */
    static int insertStacking(ResourceHandler<ItemResource> inventory, ItemStack stack) {
        if (stack.isEmpty()) return 0;
        return ResourceHandlerUtil.insertStacking(inventory, ItemResource.of(stack), stack.getCount(), null);
    }

    private static void playPickupSound(Player player) {
        var level = player.level();
        level.playSound(null, player.getX(), player.getY() + 0.5D, player.getZ(),
                SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2F,
                ((level.getRandom().nextFloat() - level.getRandom().nextFloat()) * 0.7F + 1.0F) * 2.0F);
    }

    private static int fillMatchingBoxes(ResourceHandler<ItemResource> inventory, Identifier id, int stackSize, int remaining) {
        for (int i = 0; i < inventory.size() && remaining > 0; i++) {
            var stack = ItemUtil.getStack(inventory, i);
            if (!(stack.getItem() instanceof IAmmoBox box) || box.isCreative(stack) || box.isAllTypeCreative(stack)
                    || !id.equals(box.getAmmoId(stack))) continue;
            // ItemUtil.getStack returns a copy. Replace the original slot atomically; merely
            // mutating that copy would debit the gun while leaving the ammo box unchanged.
            // A malformed/third-party stack containing multiple boxes cannot be updated as one.
            if (inventory.getAmountAsLong(i) != 1) continue;
            int count = box.getAmmoCount(stack);
            if (count < 0) continue;
            long base = Math.min(Integer.MAX_VALUE, (long) stackSize * SyncConfig.AMMO_BOX_STACK_SIZE.get());
            long capacity = Math.min(Integer.MAX_VALUE, base * (1L + box.getAmmoLevel(stack)));
            int fill = (int) Math.min(remaining, Math.max(0, capacity - count));
            if (fill <= 0) continue;
            box.setAmmoCount(stack, count + fill);
            if (replaceSingleBox(inventory, i, stack)) remaining -= fill;
        }
        return remaining;
    }

    /** Replace a singleton box without exposing a partial extraction on failure. */
    static boolean replaceSingleBox(ResourceHandler<ItemResource> inventory, int slot, ItemStack updated) {
        if (inventory.getAmountAsLong(slot) != 1) return false;
        var original = inventory.getResource(slot);
        try (Transaction transaction = Transaction.openRoot()) {
            if (inventory.extract(slot, original, 1, transaction) != 1
                    || inventory.insert(slot, ItemResource.of(updated), 1, transaction) != 1) {
                return false; // closing without commit rolls the extraction back
            }
            transaction.commit();
            return true;
        }
    }
}
