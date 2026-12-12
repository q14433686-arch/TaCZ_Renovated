package com.tacz.guns.event;

import com.tacz.guns.GunMod;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.item.IGun;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** Refresh gun state on the destination entity after a dimension change. */
@EventBusSubscriber(modid = GunMod.MOD_ID)
public class TravelToDimensionEvent {
    /**
     * Called at the return of vanilla's cross-dimension entity teleport, after the destination
     * entity has been created and populated. A null return means no replacement was created
     * for this entity; any passengers may already have traveled separately.
     * Players have their own post-change event below. This is deliberately not a listener for
     * NeoForge's cancellable pre-travel event: that event sees the old entity, and a later
     * listener can still cancel the travel.
     */
    public static void onMobDimensionChange(Entity entity) {
        if (entity instanceof LivingEntity livingEntity && !(entity instanceof Player)
                && livingEntity.getMainHandItem().getItem() instanceof IGun) {
            IGunOperator.fromLivingEntity(livingEntity).initialData();
        }
    }

    /** Players are moved by their own path and are refreshed by NeoForge after the change. */
    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.getMainHandItem().getItem() instanceof IGun) {
            IGunOperator.fromLivingEntity(player).initialData();
        }
    }
}
