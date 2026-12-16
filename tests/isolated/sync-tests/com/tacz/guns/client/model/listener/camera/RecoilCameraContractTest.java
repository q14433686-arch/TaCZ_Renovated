package com.tacz.guns.client.model.listener.camera;

import cn.sh1rocu.tacz.compat.meshloader.MeshFixtures;
import com.tacz.guns.GunMod;
import com.tacz.guns.api.client.animation.ObjectAnimationChannel;
import com.tacz.guns.compat.iris.IrisCompat;
import com.tacz.guns.config.client.RenderConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Production listener against synthetic quaternion math, player, config, Iris, and recording logger. */
class RecoilCameraContractTest {
    @BeforeEach void reset() {
        MeshFixtures.reset(); GunMod.LOGGER.reset();
        Minecraft.getInstance().player = null; IrisCompat.pack = IrisCompat.hand = false;
    }

    @Test void writeProbeIsOptInAndDoesNotChangeTheResult() {
        var camera = new CameraAnimationObject(); var listener = new CameraRotateListener(camera);
        listener.update(new float[]{1,2,3}, false);
        assertArrayEquals(new float[]{1,2,-3,1}, values(camera), 1e-6f);
        assertTrue(GunMod.LOGGER.messages.isEmpty());
        var player = new LocalPlayer(); player.x = 10; player.y = 190; Minecraft.getInstance().player = player;
        IrisCompat.pack = IrisCompat.hand = true; RenderConfig.RECOIL_DEBUG.set(true);
        listener.update(new float[]{1,2,3}, false);
        assertArrayEquals(new float[]{1,2,-3,1}, values(camera), 1e-6f);
        assertEquals(1, GunMod.LOGGER.messages.size());
        assertTrue(GunMod.LOGGER.messages.get(0).contains("camWrite"));
        Object[] args = GunMod.LOGGER.args.get(0);
        assertEquals(false, args[2]); assertEquals(3, args[3]);
        assertEquals("+10.000", args[9]); assertEquals("-170.000", args[10]);
        assertEquals(true, args[11]); assertEquals(true, args[12]);
        assertEquals(ObjectAnimationChannel.ChannelType.ROTATION, listener.getType());
    }

    @Test void quaternionInputIsConvertedBeforeTheBlendProbe() {
        var camera = new CameraAnimationObject(); var listener = new CameraRotateListener(camera);
        RenderConfig.RECOIL_DEBUG.set(true);
        listener.update(new float[]{1,2,3,4}, true);
        assertArrayEquals(new float[]{2,4,-6,2}, values(camera), 1e-6f);
        Object[] args = GunMod.LOGGER.args.get(0);
        assertEquals(true, args[2]); assertEquals(3, args[3]);
        assertEquals("+2.00000, +4.00000, +6.00000", args[4].toString());
    }

    @Test void initialValueProbeLeavesTheSameReturnedQuaternion() {
        var camera = new CameraAnimationObject(); camera.cameraRenderer.x = 1; camera.cameraRenderer.y = 2; camera.cameraRenderer.z = 3;
        var listener = new CameraRotateListener(camera);
        float[] expected = listener.initialValue(); assertTrue(GunMod.LOGGER.messages.isEmpty());
        RenderConfig.RECOIL_DEBUG.set(true);
        assertArrayEquals(expected, listener.initialValue(), 1e-6f);
        assertTrue(GunMod.LOGGER.messages.get(0).contains("camInit"));
    }

    @Test void unavailableConfigOrBrokenDiagnosticLoggerDoesNotInterruptAnimation() {
        var camera = new CameraAnimationObject(); var listener = new CameraRotateListener(camera);
        RenderConfig.RECOIL_DEBUG = null;
        assertDoesNotThrow(() -> listener.update(new float[]{2,3,4}, false));
        assertArrayEquals(new float[]{2,3,-4,1}, values(camera), 1e-6f);
        MeshFixtures.reset(); RenderConfig.RECOIL_DEBUG.fail = true;
        assertDoesNotThrow(listener::initialValue);
        RenderConfig.RECOIL_DEBUG.fail = false; RenderConfig.RECOIL_DEBUG.set(true); GunMod.LOGGER.throwOnInfo = true;
        assertDoesNotThrow(() -> listener.update(new float[]{3,4,5}, false));
        assertArrayEquals(new float[]{3,4,-5,1}, values(camera), 1e-6f);
        assertDoesNotThrow(listener::initialValue);
    }

    private static float[] values(CameraAnimationObject camera) {
        var q = camera.rotationQuaternion; return new float[]{q.x(), q.y(), q.z(), q.w()};
    }
}
