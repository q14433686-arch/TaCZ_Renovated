package com.tacz.guns.item;

import com.tacz.guns.api.item.ammo.AmmoSource;
import com.tacz.guns.api.item.ammo.AmmoSourceProvider;
import com.tacz.guns.api.item.ammo.AmmoSourceRegistry;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import com.tacz.guns.resource.pojo.data.gun.FeedType;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.EmptyResourceHandler;

/** Test fixture only: no real loader, player, inventory, event bus or gun data. */
final class ReloadFixture implements AutoCloseable {
    final ServerPlayer player = new ServerPlayer(new ServerLevel(), EmptyResourceHandler.instance());
    final Reserve source = new Reserve();
    final AmmoSourceProvider provider = (shooter, gun) -> shooter == player ? source : null;

    ReloadFixture() { AmmoSourceRegistry.register(provider); }
    @Override public void close() { AmmoSourceRegistry.unregister(provider); }

    static final class Reserve implements AmmoSource {
        int amount;
        int maxConsume = Integer.MAX_VALUE;
        int maxReturn = Integer.MAX_VALUE;
        boolean forceHasAmmo;
        Runnable onConsume;
        public boolean hasAmmo(LivingEntity shooter, ItemStack gun) { return forceHasAmmo || amount > 0; }
        public int consumeAmmo(LivingEntity shooter, ItemStack gun, int requested) {
            int consumed = Math.min(amount, Math.min(maxConsume, requested));
            amount -= consumed;
            if (onConsume != null) { var hook = onConsume; onConsume = null; hook.run(); }
            return consumed;
        }
        public int returnAmmo(LivingEntity shooter, ItemStack gun, int offered) {
            int returned = Math.min(maxReturn, offered);
            amount += returned;
            return returned;
        }
    }
    ItemStack gun(int capacity, int magazine, FeedType feed, Bolt bolt) {
        var stack = new ItemStack(new AbstractGunItem());
        stack.capacity = capacity;
        stack.magazine = magazine;
        stack.index = new CommonGunIndex();
        stack.index.data.reload.type = feed;
        stack.index.data.bolt = bolt;
        return stack;
    }
    ModernKineticGunScriptAPI api(ItemStack stack) {
        var api = new ModernKineticGunScriptAPI();
        api.setItemStack(stack);
        api.setShooter(player);
        return api;
    }
    int total(ItemStack stack) { return source.amount + stack.magazine + (stack.barrel ? 1 : 0); }
}
