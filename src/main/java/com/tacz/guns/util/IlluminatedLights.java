package com.tacz.guns.util;

import com.tacz.guns.compat.iris.IrisCompat;
import com.tacz.guns.config.client.RenderConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.minecraft.util.LightCoordsUtil;

/**
 * {@code _illuminated} 骨骼的光照取值 —— 立方体层与 poly_mesh 层共用。
 *
 * <h2>可选的真实天空光照策略</h2>
 * 默认使用全亮常量 0xF000F0。仅在光影包启用且
 * {@code RenderConfig.ILLUMINATED_REAL_SKY} 打开时，block 保持 15、sky 改取传入的
 * 环境光照；无光影或开关关闭时行为不变。立方体与 poly_mesh 共用这一策略，GPU mesh
 * 使用量化后的环境光照。
 *
 * <p>这是供不同光影包对照的选项，不代表已经修复日月亮度或遮挡问题。</p>
 */
@OnlyIn(Dist.CLIENT)
public final class IlluminatedLights {

    public static final int FULL_BRIGHT = 0xF000F0;

    private IlluminatedLights() {
    }

    /**
     * @param environmentLight 该部件不发光时本会拿到的 packed light（sky 列的来源）
     * @return 发光部件应使用的 packed light
     */
    public static int resolve(int environmentLight) {
        return resolve(environmentLight, usesRealSky());
    }

    /** Capture the effective policy once when a GPU bake needs a stable cache key. */
    public static boolean usesRealSky() {
        return readToggle() && IrisCompat.isUsingRenderPack();
    }

    /** Resolve with a previously captured policy; use {@link #resolve(int)} for ordinary draws. */
    public static int resolve(int environmentLight, boolean realSky) {
        if (!realSky) {
            return FULL_BRIGHT;
        }
        int sky = (environmentLight >>> 20) & 0xF;
        return LightCoordsUtil.pack(15, sky);
    }

    private static boolean readToggle() {
        try {
            return RenderConfig.ILLUMINATED_REAL_SKY.get();
        } catch (Throwable t) {
            // 配置尚未加载（理论上不发生）：退回原版全亮行为。
            return false;
        }
    }
}
