package com.tacz.guns.client.event;

import com.tacz.guns.GunMod;
import com.tacz.guns.client.particle.NativeMuzzleEffects;
import com.tacz.guns.client.particle.bedrock.particle.world.WorldEmitterManager;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * 1.2 粒子族的 26.2 接线层。
 *
 * <p>姊妹仓（Fabric）用 {@code ClientTickEvents.END_CLIENT_TICK} 与
 * {@code LevelRenderEvents.COLLECT_SUBMITS} 直接把 Snowstorm 发射器推进渲染管线。
 * 本线对应的两个钩子是 {@link ClientTickEvent.Post} 与
 * {@link SubmitCustomGeometryEvent}——后者正是 26.2 里在粒子提交之后、
 * 不透明几何之前拿到 {@link net.minecraft.client.renderer.SubmitNodeCollector} 的入口，
 * 语义与 Fabric 的 COLLECT_SUBMITS 一致。</p>
 */
@EventBusSubscriber(modid = GunMod.MOD_ID, value = Dist.CLIENT)
public final class ClientParticleEvents {
    private static boolean registered;

    private ClientParticleEvents() {
    }

    /** 由客户端初始化调用（幂等）。 */
    public static void register() {
        registered = true;
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        if (!registered) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        WorldEmitterManager.getInstance().onClientTick(mc);
    }

    @SubscribeEvent
    public static void onSubmitGeometry(SubmitCustomGeometryEvent event) {
        if (!registered) {
            return;
        }
        var camera = event.getLevelRenderState().cameraRenderState;
        WorldEmitterManager.getInstance().onSubmitGeometry(event.getSubmitNodeCollector(), camera.pos);
        NativeMuzzleEffects.onSubmitGeometry(event.getSubmitNodeCollector(), camera.pos);
    }

    /**
     * 渲染阶段末尾清理与关卡绑定的瞬时状态；本仓只需要在整帧结束后丢弃已失效的冒烟/光斑。
     */
    @SubscribeEvent
    public static void afterLevel(RenderLevelStageEvent.AfterLevel event) {
        // 目前没有逐帧状态需要在此收尾，保留钩子以便后续 E 批（光照/表面投影）接入。
    }
}
