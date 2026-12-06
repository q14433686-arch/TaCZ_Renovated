package com.tacz.guns.api.item.ammo;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;

/**
 * Selects a custom {@link AmmoSource} for an entity and gun.
 *
 * <p>Return {@code null} when the provider does not own the entity's ammunition. Providers are
 * consulted in registration order and the first non-null source wins. Register through
 * {@link AmmoSourceRegistry#register(AmmoSourceProvider)} once during common initialization on
 * both physical sides; client prediction cannot inspect server-only storage. Lookup must be
 * read-only and stable while one game-thread action resolves and consumes ammunition.</p>
 */
@FunctionalInterface
public interface AmmoSourceProvider {
    @Nullable
    AmmoSource findAmmoSource(LivingEntity shooter, ItemStack gunItem);
}
