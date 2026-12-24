package me.xjqsh.lrtactical.client.camera;

import net.neoforged.neoforge.client.event.ViewportEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * 爆炸屏幕震动（上游 {@code ClientEventsHandler#handleShakeClient} 与 {@code #computeCameraAngles}）。
 *
 * <p>公式逐字照搬上游（上游注释称来自 SuperbWarfare）。上游的倍率来自客户端配置
 * {@code explodeScreenShakeMultiplier}（默认 1.0）；本移植没有 LR 配置界面，固定为默认值 1.0。
 * 衰减 {@code lerp(0.05 * partialTick, time, 0)} 按渲染帧执行，所以和上游一样会随帧率略有不同。
 */
public final class ScreenShake {
    private static final float MULTIPLIER = 1.0F;

    private static double shakeTime;
    private static double shakeRadius;
    private static double shakeAmplitude;
    private static Vec3 shakePos = Vec3.ZERO;
    private static double shakeType;
    private static LocalPlayer owner;

    private ScreenShake() {
    }

    public static void start(double time, double radius, double amplitude, Vec3 position) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator() || MULTIPLIER <= 0 || position == null
                || !Double.isFinite(time) || !Double.isFinite(radius) || !Double.isFinite(amplitude)
                || !Double.isFinite(position.x) || !Double.isFinite(position.y) || !Double.isFinite(position.z)
                || time <= 0 || radius <= 0 || amplitude <= 0) {
            return;
        }
        owner = player;
        // Bound malformed server data before it can produce unbounded or non-finite camera angles.
        shakeTime = Math.min(time, 200.0);
        shakeRadius = Math.min(radius, 1024.0);
        shakeAmplitude = Math.min(amplitude, 360.0) * Mth.DEG_TO_RAD * MULTIPLIER;
        shakePos = position;
        shakeType = 2 * (Math.random() - 0.5);
    }

    /** 立即结束当前震动（客户端测试用它让后续截图回到静止镜头）。 */
    public static void stop() {
        shakeTime = 0;
        owner = null;
    }

    /** A queued effect from a previous connection/world must never affect a replacement player. */
    public static void onClientTick(Minecraft mc) {
        if (owner != null && (mc.player != owner || mc.level != owner.level())) {
            stop();
        }
    }

    public static boolean isActive() {
        return shakeTime > 0;
    }

    public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (shakeTime <= 0) {
            return;
        }
        shakeTime = Mth.lerp(0.05 * event.getPartialTick(), shakeTime, 0);
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player != owner || shakeTime <= 1.0E-3) {
            stop();
            return;
        }
        float distanceFactor = (float) Math.clamp(1 - player.position().distanceTo(shakePos) / shakeRadius, 0, 1);
        boolean onVehicle = player.getVehicle() != null;
        double f = shakeTime * Math.sin(0.5 * Math.PI * shakeTime) * shakeAmplitude * distanceFactor
                * (onVehicle ? 0.1 : 1);

        float yaw = event.getYaw();
        float pitch = event.getPitch();
        float roll = event.getRoll();
        if (shakeType > 0) {
            event.setYaw((float) (yaw + f * shakeType));
            event.setPitch((float) (pitch - f * shakeType));
            event.setRoll((float) (roll - f));
        } else {
            event.setYaw((float) (yaw - f * shakeType));
            event.setPitch((float) (pitch + f * shakeType));
            event.setRoll((float) (roll + f));
        }
    }
}
