package com.tacz.guns.client.event;

import cn.sh1rocu.tacz.compat.meshloader.MeshFixtures;
import com.tacz.guns.GunMod;
import com.tacz.guns.compat.iris.IrisCompat;
import com.tacz.guns.config.client.RenderConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static com.tacz.guns.client.event.CameraRecoilFixture.*;

/** Extracted production method with a synthetic clock, spline, player, config and logger. */
class CameraRecoilApplicationContractTest {
    private LocalPlayer player;
    private final ViewportEvent.ComputeCameraAngles event = new ViewportEvent.ComputeCameraAngles(12, -7);

    @BeforeEach void reset() {
        MeshFixtures.reset(); GunMod.LOGGER.reset();
        IrisCompat.pack = IrisCompat.hand = false;
        player = new LocalPlayer(); player.x = 10; player.y = 190; Minecraft.getInstance().player = player;
        shootTimeStamp = 1000; GunTime.now = 1040; xRotO = yRotO = 0;
        pitchSplineFunction = new Spline(); pitchSplineFunction.value = 1.5;
        yawSplineFunction = new Spline(); yawSplineFunction.value = -2;
    }

    @Test void disabledProbePreservesPitchYawAndAccumulatedSplineState() {
        CameraRecoilFixture.applyCameraRecoil(event);
        assertEquals(8.5f, player.x); assertEquals(192f, player.y);
        assertEquals(1.5, xRotO); assertEquals(-2, yRotO);
        assertTrue(GunMod.LOGGER.messages.isEmpty());
        pitchSplineFunction.value = 2; yawSplineFunction.value = -1;
        CameraRecoilFixture.applyCameraRecoil(event);
        assertEquals(8f, player.x); assertEquals(191f, player.y);
        assertEquals(2, xRotO); assertEquals(-1, yRotO);
        assertTrue(GunMod.LOGGER.messages.isEmpty());
    }

    @Test void activeProbeReportsActualDeltasPlayerEventAndShaderState() {
        RenderConfig.RECOIL_DEBUG.set(true); IrisCompat.pack = IrisCompat.hand = true;
        CameraRecoilFixture.applyCameraRecoil(event);
        assertEquals(8.5f, player.x); assertEquals(192f, player.y);
        assertEquals(1, GunMod.LOGGER.messages.size());
        assertTrue(GunMod.LOGGER.messages.get(0).contains("RecoilDebug] apply"));
        Object[] args = GunMod.LOGGER.args.get(0);
        assertEquals(40L, args[0]);
        assertEquals("+1.5000", args[1]); assertEquals("-2.0000", args[2]);
        assertEquals("+8.5000", args[3]); assertEquals("-168.0000", args[4]);
        assertEquals("+12.0000", args[5]); assertEquals("-7.0000", args[6]);
        assertEquals(true, args[7]); assertEquals(true, args[8]);
    }

    @Test void unchangedInvalidOrAbsentRecoilDoesNotEmitTheApplyProbe() {
        RenderConfig.RECOIL_DEBUG.set(true);
        pitchSplineFunction.valid = yawSplineFunction.valid = false;
        CameraRecoilFixture.applyCameraRecoil(event);
        assertEquals(10f, player.x); assertEquals(190f, player.y);
        assertTrue(GunMod.LOGGER.messages.isEmpty());
        pitchSplineFunction.valid = true; pitchSplineFunction.value = 0;
        CameraRecoilFixture.applyCameraRecoil(event);
        assertTrue(GunMod.LOGGER.messages.isEmpty());
        Minecraft.getInstance().player = null; pitchSplineFunction.value = 2;
        CameraRecoilFixture.applyCameraRecoil(event);
        assertTrue(GunMod.LOGGER.messages.isEmpty());
    }

    @Test void unavailableConfigurationAndLoggingCannotInterruptRecoil() {
        RenderConfig.RECOIL_DEBUG = null;
        assertDoesNotThrow(() -> CameraRecoilFixture.applyCameraRecoil(event));
        assertEquals(8.5f, player.x); assertEquals(192f, player.y);
        MeshFixtures.reset(); RenderConfig.RECOIL_DEBUG.fail = true; pitchSplineFunction.value = 2;
        assertDoesNotThrow(() -> CameraRecoilFixture.applyCameraRecoil(event));
        assertEquals(8f, player.x);
        RenderConfig.RECOIL_DEBUG.fail = false; RenderConfig.RECOIL_DEBUG.set(true);
        GunMod.LOGGER.throwOnInfo = true; yawSplineFunction.value = -1;
        assertDoesNotThrow(() -> CameraRecoilFixture.applyCameraRecoil(event));
        assertEquals(191f, player.y); assertEquals(-1, yRotO);
    }
}
