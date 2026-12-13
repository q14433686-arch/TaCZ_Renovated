package com.tacz.guns.resource;

import java.util.Map;

/**
 * 版本谓词的门面。
 *
 * <p>Fabric 分支直接用 loader 的 {@code Version}/{@code VersionPredicate}；
 * 本线不依赖 loader 的版本 API，统一走已经脱离 loader 的
 * {@link GunPackVersionPredicate}（26.2 原有实现，支持 Fabric 风格通配与 Maven 区间并集）。</p>
 */
public final class GunPackVersions {
    private GunPackVersions() {
    }

    public static boolean matches(String spec, String version) {
        return GunPackVersionPredicate.matches(spec, version);
    }

    static boolean dependenciesMatch(Map<String, String> dependencies, boolean advisoryMinecraft) {
        if (dependencies == null) return true;
        for (var entry : dependencies.entrySet()) {
            String id = entry.getKey();
            if (advisoryMinecraft && id.equals("minecraft")) continue;
            // 本仓把 lrtactical 作为内置层一起打包，不是第二个 mod 容器。
            String version = id.equals("lrtactical") ? "0.3.0" : net.neoforged.fml.ModList.get()
                    .getModContainerById(id)
                    .map(mod -> mod.getModInfo().getVersion().toString())
                    .orElse(null);
            if (version == null || !matches(entry.getValue(), version)) return false;
        }
        return true;
    }
}
