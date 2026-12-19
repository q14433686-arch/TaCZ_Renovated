package com.tacz.guns.compat.playeranimator.pal;

import com.tacz.guns.compat.playeranimator.PlayerAnimatorCompat;
import com.zigythebird.playeranim.animation.PlayerAnimationController;
import com.zigythebird.playeranim.api.PlayerAnimationFactory;
import com.zigythebird.playeranimcore.api.firstPerson.FirstPersonMode;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Avatar;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Production registration method with PAL/MC substitutes; does not load PAL or a game. */
class PalAnimationFactoryContractTest {
    private static final Identifier NORMAL = new Identifier("tacz", "lower");

    @BeforeEach void setup() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.clear();
        PlayerAnimationController.constructions = 0;
        PalAnimationManagerExtract.register(NORMAL, 93);
        PalAnimationManagerExtract.register(PlayerAnimatorCompat.ROTATION_ANIMATION, 96);
    }

    @Test void localAndRemoteClientPlayersStillReceiveTheCorrectLayers() {
        var factory = PlayerAnimationFactory.ANIMATION_DATA_FACTORY;
        var local = new LocalPlayer();
        var remote = new AbstractClientPlayer();
        var normal = assertInstanceOf(PlayerAnimationController.class, factory.create(NORMAL, local));
        var rotation = assertInstanceOf(PlayerAnimationController.class, factory.create(PlayerAnimatorCompat.ROTATION_ANIMATION, remote));
        assertSame(local, normal.avatar);
        assertSame(remote, rotation.avatar);
        assertEquals(FirstPersonMode.DISABLED, normal.firstPerson);
        assertEquals(FirstPersonMode.DISABLED, rotation.firstPerson);
        assertNull(normal.modifier);
        var modifier = assertInstanceOf(SafeAdjustmentModifier.class, rotation.modifier);
        assertSame(remote, modifier.adjustment().avatar());
        assertEquals(2, PlayerAnimationController.constructions);
    }

    @Test void mannequinsAndServerPlayersDoNotConstructClientControllers() {
        var factory = PlayerAnimationFactory.ANIMATION_DATA_FACTORY;
        for (var id : new Identifier[]{NORMAL, PlayerAnimatorCompat.ROTATION_ANIMATION}) {
            assertNull(factory.create(id, new Avatar()), "non-player Avatar");
            assertNull(factory.create(id, new ServerPlayer()), "integrated-server player");
        }
        assertEquals(0, PlayerAnimationController.constructions);
    }
}
