package com.tacz.guns.event;

import com.tacz.guns.GunMod;
import net.minecraft.world.InteractionResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * NeoForge replacement for the sister's Fabric {@code UseBlockCallback}/{@code
 * AttackBlockCallback} wiring of {@link DisplayRackInteractions} (sister TaCZFabric.java
 * L120-121).
 *
 * <p>The left-click listener runs at {@link EventPriority#HIGH} so a successful rack item
 * removal cancels the event BEFORE {@link PreventGunClick} (default priority) runs -
 * otherwise holding a gun would swallow the removal click. A PASS result never cancels,
 * leaving vanilla block breaking exactly as vanilla defines it.</p>
 */
@EventBusSubscriber(modid = GunMod.MOD_ID)
public class DisplayRackEventHooks {
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        InteractionResult result = DisplayRackInteractions.use(event.getEntity(), event.getLevel(),
                event.getHand(), event.getHitVec());
        if (result == InteractionResult.SUCCESS || result == InteractionResult.CONSUME) {
            event.setCancellationResult(result);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        InteractionResult result = DisplayRackInteractions.attack(event.getEntity(), event.getLevel(),
                event.getHand(), event.getPos(), event.getFace());
        if (result == InteractionResult.SUCCESS || result == InteractionResult.CONSUME) {
            // 26.2 LeftClickBlock carries no cancellation result (unlike RightClickBlock);
            // setCanceled(true) flips useBlock/useItem to TriState.FALSE - the same full
            // block of this click that PreventGunClick relies on - so the vanilla
            // START_DESTROY_BLOCK never fires after the rack item was removed. Sister's
            // Fabric CONSUME return had exactly this effect.
            event.setCanceled(true);
        }
    }
}
