package com.tacz.guns.resource;

import net.neoforged.fml.ModList;

import java.util.Map;

/** Native predicates for existing packs, plus the Maven intervals used in universal packs.
 *
 * <p>NeoForge 26.2 适配：Fabric {@code Version}/{@code VersionPredicate} 改为本线的
 * {@link GunPackVersionPredicate}（加载器无关，已支持 Fabric 风格合取/通配与 Maven 区间）；
 * {@code FabricLoader} 改为 {@code ModList}。</p>
 */
public final class GunPackVersions {
    private GunPackVersions() {}

    public static boolean matches(String spec, String version) {
        return GunPackVersionPredicate.matches(spec, version);
    }

    static boolean dependenciesMatch(Map<String, String> dependencies, boolean advisoryMinecraft) {
        if (dependencies == null) return true;
        for (var entry : dependencies.entrySet()) {
            String id = entry.getKey();
            if (advisoryMinecraft && id.equals("minecraft")) continue;
            // This is a bundled port, not a second mod container with TaCZ's version.
            String version = id.equals("lrtactical") ? "0.3.0" : ModList.get()
                    .getModContainerById(id).map(mod -> mod.getModInfo().getVersion().toString()).orElse(null);
            if (version == null || !matches(entry.getValue(), version)) return false;
        }
        return true;
    }
}
