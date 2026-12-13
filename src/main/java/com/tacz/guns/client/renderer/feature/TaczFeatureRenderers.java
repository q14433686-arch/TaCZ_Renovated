package com.tacz.guns.client.renderer.feature;

import com.tacz.guns.GunMod;
import net.neoforged.neoforge.client.event.RegisterFeatureRenderersEvent;

/**
 * TACZ 26.2 自定义 FeatureRenderers 注册入口
 * <p>
 * 26.2 对应 API：{@link RegisterFeatureRenderersEvent}（mod 总线，客户端）。
 * <p>
 * 用法：由 {@link com.tacz.guns.client.init.ClientSetupEvent} 在
 * {@code RegisterFeatureRenderersEvent} 上调用 {@link #register(RegisterFeatureRenderersEvent)}。
 */
public final class TaczFeatureRenderers {

    private TaczFeatureRenderers() {
    }

    /**
     * 注册所有 TACZ 自定义 FeatureRenderer
     * <p>
     * 当前注册:
     * <ul>
     *   <li>{@link GunModelFeatureRenderer} - 枪械 Bedrock 模型渲染</li>
     *   <li>未来: AttachmentModelFeatureRenderer, MuzzleFlashRenderer 等</li>
     * </ul>
     */
    public static void register(RegisterFeatureRenderersEvent event) {
        GunMod.LOGGER.info("[TACZ] Registering FeatureRenderers for 26.2...");

        // 枪械模型
        event.register(
                GunModelFeatureRenderer.TYPE,
                new GunModelFeatureRenderer()
        );

        // 未来: 附件模型 (AttachmentModelFeatureRenderer)
        // FeatureRendererRegistry.register(
        //     AttachmentModelFeatureRenderer.TYPE,
        //     AttachmentModelFeatureRenderer::new
        // );

        GunMod.LOGGER.info("[TACZ] FeatureRenderers registered.");
    }
}
