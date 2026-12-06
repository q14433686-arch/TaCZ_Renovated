package com.tacz.guns.api.item.ammo;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.OptionalInt;

/**
 * A replaceable source of physical ammunition for a living entity.
 *
 * <p>Implementations may bridge inventories owned by another mod. The same implementation can be
 * used on both logical sides: {@link #hasAmmo(LivingEntity, ItemStack)} is also queried by client
 * animation and prediction code, while {@link #consumeAmmo(LivingEntity, ItemStack, int)} is called
 * by authoritative gameplay code.</p>
 *
 * <p>Dummy ammunition stored on the gun and creative/infinite-ammo rules are handled by TaCZ before
 * this source is queried.</p>
 */
public interface AmmoSource {
    /**
     * Checks whether this source contains at least one round compatible with {@code gunItem}.
     * This method must not mutate the source.
     */
    boolean hasAmmo(LivingEntity shooter, ItemStack gunItem);

    /**
     * Consumes up to {@code requestedAmount} compatible rounds from the source. Do not
     * mutate {@code gunItem}; callers settle its magazine or chamber separately.
     *
     * @return the number of rounds consumed, between {@code 0} and {@code requestedAmount}
     */
    int consumeAmmo(LivingEntity shooter, ItemStack gunItem, int requestedAmount);

    /**
     * Optional exact, non-negative availability for local display and burst prediction.
     * Empty means the provider can report only {@link #hasAmmo}; this query is read-only
     * and never replaces server-side consumption. A present count must agree with
     * {@code hasAmmo} for the same source state. Old implementations need not override it.
     *
     * @return a non-null optional containing an exact count, or empty if unknown
     */
    default OptionalInt getAvailableAmmoCount(LivingEntity shooter, ItemStack gunItem) {
        return OptionalInt.empty();
    }

    /**
     * Accept up to {@code offered} rounds back into this source on the server game thread.
     * Change the source atomically, but do not mutate {@code gunItem}: the caller settles
     * the loaded rounds after this method returns. If the operation throws, it must leave
     * the source unchanged; callers cannot infer a partial acceptance from an exception.
     * The default refuses every round, so an old addon cannot accidentally create items
     * in an unrelated vanilla inventory. Return the number actually accepted.
     */
    default int returnAmmo(LivingEntity shooter, ItemStack gunItem, int offered) {
        return 0;
    }
}
