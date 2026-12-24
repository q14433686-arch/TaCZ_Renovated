package com.tacz.guns.client.compat;

import com.tacz.guns.GunMod;
import com.tacz.guns.resource.network.CommonNetworkCache;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.fml.ModList;

/**
 * 1.2.0 批4：对齐姊妹 {@code client/compat/RecipeViewerReloadBridge} 的意图——远程枪包同步到达后，
 * 让可选配方查看器（JEI / REI）重建配方快照，否则同步来的新枪/工作台/配件/弹药查询在查看器里看不到。
 *
 * <p><b>NeoForge 差异</b>：姊妹通过 JEI client lifecycle mixin 抓 {@code ResourceManagerReloadListener}
 * 做轻量刷新，并对 REI 调用 Fabric REI 内部 API（cn.sh1rocu #ReiPackRefresh）。target 是 NeoForge 原生
 * JEI 27 / REI 21，没有这两条通道；因此按姊妹设计中「无法识别查看器实现时，每个连接只做一次资源重载回退」
 * 的分支实现：检测到 JEI/REI 任一存在时，在枪包同步后的下一个 client tick 执行一次
 * {@code client.reloadResourcePacks()}，由各查看器自己的资源重载监听器重建数据。集成服（内存连接）不请求。
 */
@OnlyIn(Dist.CLIENT)
public final class RecipeViewerReloadBridge {
    private static boolean reloadRequested;
    private static boolean reloadInProgress;
    private static boolean fallbackUsed;

    private RecipeViewerReloadBridge() {
    }

    /** 枪包缓存装入 + 客户端索引重建完成后调用（仅远端连接）。 */
    public static void requestReload() {
        if (hasViewer()) {
            reloadRequested = true;
        }
    }

    /** 离开世界时丢弃待办。 */
    public static void clear() {
        reloadRequested = false;
        reloadInProgress = false;
        fallbackUsed = false;
    }

    /** 由 ClientGameEvents#onClientTickPost 调用。 */
    public static void tick(Minecraft client) {
        if (!reloadRequested || reloadInProgress || client.level == null || client.player == null) {
            return;
        }
        reloadRequested = false;
        if (fallbackUsed) {
            return;
        }
        fallbackUsed = true;
        reloadInProgress = true;
        GunMod.LOGGER.info("[TACZ Recipe Viewer] Refreshing after gun-pack sync ({} table(s), {} recipe(s)).",
                CommonNetworkCache.INSTANCE.getAllBlocks().size(), CommonNetworkCache.INSTANCE.getAllTableRecipes().size());
        try {
            client.reloadResourcePacks().whenComplete((unused, throwable) -> client.execute(() -> {
                reloadInProgress = false;
                if (throwable == null) {
                    GunMod.LOGGER.info("[TACZ Recipe Viewer] Gun-pack resource refresh completed.");
                } else {
                    GunMod.LOGGER.warn("[TACZ Recipe Viewer] Gun-pack resource refresh failed; recipe viewer data may be stale.",
                            throwable);
                }
            }));
        } catch (RuntimeException exception) {
            reloadInProgress = false;
            GunMod.LOGGER.warn("[TACZ Recipe Viewer] Could not start the client resource refresh.", exception);
        }
    }

    private static boolean hasViewer() {
        ModList list = ModList.get();
        return list != null && (list.isLoaded("jei") || list.isLoaded("roughlyenoughitems") || list.isLoaded("rei"));
    }
}