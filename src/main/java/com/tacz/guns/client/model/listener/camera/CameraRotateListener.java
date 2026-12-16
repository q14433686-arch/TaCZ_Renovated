package com.tacz.guns.client.model.listener.camera;

import com.tacz.guns.api.client.animation.AnimationListener;
import com.tacz.guns.api.client.animation.ObjectAnimationChannel;
import com.tacz.guns.util.math.MathUtil;
import org.joml.Quaternionf;

import java.util.Locale;

public class CameraRotateListener implements AnimationListener {
    private final CameraAnimationObject camera;

    public CameraRotateListener(CameraAnimationObject camera) {
        this.camera = camera;
    }

    @Override
    public void update(float[] values, boolean blend) {
        if (values.length == 4) {
            values = MathUtil.toEulerAngles(values);
        }
        float xRot = values[0];
        float yRot = values[1];
        float zRot = -values[2];
        // 在关键帧中储存的旋转数值并不是摄像头的旋转数值，是世界箱体的旋转数值
        // 最终需要存入rotationQuaternion的是摄像机的旋转（即世界箱体旋转的反相）
        if (blend) {
            float[] q = MathUtil.toQuaternion(xRot, yRot, zRot);
            Quaternionf quaternion = MathUtil.toQuaternion(q);
            MathUtil.blendQuaternion(camera.rotationQuaternion, quaternion);
        } else {
            MathUtil.toQuaternion(xRot, yRot, zRot, camera.rotationQuaternion);
        }
        if (recoilDebugEnabled()) {
            debugLogWrite(blend, values);
        }
    }

    /** The diagnostic is optional and must not change the animation if configuration is unavailable. */
    private static boolean recoilDebugEnabled() {
        try {
            return com.tacz.guns.config.client.RenderConfig.RECOIL_DEBUG != null
                    && com.tacz.guns.config.client.RenderConfig.RECOIL_DEBUG.get();
        } catch (RuntimeException | LinkageError ignored) {
            return false;
        }
    }

    private void debugLogWrite(boolean blend, float[] values) {
        try {
            net.minecraft.client.player.LocalPlayer player = net.minecraft.client.Minecraft.getInstance().player;
            float yaw = player == null ? Float.NaN : net.minecraft.util.Mth.wrapDegrees(player.getYRot());
            float pitch = player == null ? Float.NaN : player.getXRot();
            StringBuilder in = new StringBuilder();
            for (int i = 0; i < values.length; i++) {
                if (i > 0) in.append(", ");
                in.append(format(values[i]));
            }
            Quaternionf q = camera.rotationQuaternion;
            com.tacz.guns.GunMod.LOGGER.info(
                    "[TACZ RecoilDebug] camWrite self={} cam={} blend={} inLen={} in=[{}] out=({},{},{},{}) facing=({},{}) shader={} irisHand={}",
                    Integer.toHexString(System.identityHashCode(this)), Integer.toHexString(System.identityHashCode(camera)),
                    blend, values.length, in, format(q.x()), format(q.y()), format(q.z()), format(q.w()),
                    String.format(Locale.ROOT, "%+.3f", pitch), String.format(Locale.ROOT, "%+.3f", yaw),
                    com.tacz.guns.compat.iris.IrisCompat.isUsingRenderPack(),
                    com.tacz.guns.compat.iris.IrisCompat.isHandRendererActive());
        } catch (RuntimeException | LinkageError ignored) {
            // Logging is diagnostic only.
        }
    }

    @Override
    public float[] initialValue() {
        float[] value = MathUtil.toQuaternion(camera.cameraRenderer.getRotateAngleX(), camera.cameraRenderer.getRotateAngleY(), camera.cameraRenderer.getRotateAngleZ());
        if (recoilDebugEnabled()) {
            debugLogInitial(value);
        }
        return value;
    }

    private void debugLogInitial(float[] value) {
        try {
            com.tacz.guns.GunMod.LOGGER.info(
                    "[TACZ RecoilDebug] camInit self={} cam={} nodeEuler=({},{},{}) q0=({},{},{},{})",
                    Integer.toHexString(System.identityHashCode(this)), Integer.toHexString(System.identityHashCode(camera)),
                    format(camera.cameraRenderer.getRotateAngleX()), format(camera.cameraRenderer.getRotateAngleY()),
                    format(camera.cameraRenderer.getRotateAngleZ()), format(value[0]), format(value[1]),
                    format(value[2]), format(value[3]));
        } catch (RuntimeException | LinkageError ignored) {
            // Logging is diagnostic only.
        }
    }

    private static String format(float value) {
        return String.format(Locale.ROOT, "%+.5f", value);
    }

    @Override
    public ObjectAnimationChannel.ChannelType getType() {
        return ObjectAnimationChannel.ChannelType.ROTATION;
    }
}
