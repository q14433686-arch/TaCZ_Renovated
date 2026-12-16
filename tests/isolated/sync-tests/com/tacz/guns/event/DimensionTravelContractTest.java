package com.tacz.guns.event;

import org.junit.jupiter.api.Test;

import static com.tacz.guns.event.DimensionTravelFixture.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Checks extracted callbacks against substitutes, not actual teleport, event dispatch or mixin application. */
class DimensionTravelContractTest {
    @Test void successfulMobCopyInitializesTheReturnedEntityNotTheSource() {
        var source = new LivingEntity(); source.equipGun();
        var destination = new LivingEntity(); destination.equipGun();
        new DimensionTravelFixture().afterCrossDimensionReturn(destination);
        assertEquals(0, source.initializations);
        assertEquals(1, destination.initializations);
    }

    @Test void nullNonLivingAndUnarmedReturnsDoNotInitializeGunState() {
        var callback = new DimensionTravelFixture();
        var unarmed = new LivingEntity();
        callback.afterCrossDimensionReturn(null);
        callback.afterCrossDimensionReturn(new Entity());
        callback.afterCrossDimensionReturn(unarmed);
        assertEquals(0, unarmed.initializations);
    }

    @Test void playersAreExcludedFromTheMobCallbackAndUseTheirOwnEvent() {
        var player = new ServerPlayer(); player.equipGun();
        new DimensionTravelFixture().afterCrossDimensionReturn(player);
        assertEquals(0, player.initializations);
        TravelToDimensionEvent.onPlayerChangedDimension(new PlayerEvent.PlayerChangedDimensionEvent(player));
        assertEquals(1, player.initializations);
    }

    @Test void thePlayerHandlerStillIgnoresNonServerAndUnarmedPlayers() {
        var clientPlayer = new Player(); clientPlayer.equipGun();
        var unarmedServerPlayer = new ServerPlayer();
        TravelToDimensionEvent.onPlayerChangedDimension(new PlayerEvent.PlayerChangedDimensionEvent(clientPlayer));
        TravelToDimensionEvent.onPlayerChangedDimension(new PlayerEvent.PlayerChangedDimensionEvent(unarmedServerPlayer));
        assertEquals(0, clientPlayer.initializations);
        assertEquals(0, unarmedServerPlayer.initializations);
    }
}
