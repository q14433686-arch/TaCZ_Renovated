package com.tacz.guns.mixin.client.iris;

import com.tacz.guns.compat.iris.IrisWorldHookSignatures;
import net.neoforged.fml.loading.FMLLoader;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.io.IOException;
import java.util.List;
import java.util.Set;

/**
 * Applies TACZ Iris-internal mixins only when Iris is on the loading list.
 * Evidence: ② loader-11.0.15 {@code LoadingModList#getModFileById(String)} —
 * {@code ModList.get()} is not initialized yet when mixin plugins run.
 */
public final class IrisCompatMixinPlugin implements IMixinConfigPlugin {
    private static final Logger LOGGER = LoggerFactory.getLogger("tacz");
    private Boolean worldHooksCompatible;

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        var iris = FMLLoader.getCurrent().getLoadingModList().getModFileById("iris");
        if (iris == null) return false;
        if (!mixinClassName.endsWith(".IrisWorldShaderMixin")
                && !mixinClassName.endsWith(".IrisWorldPhaseMixin")
                && !mixinClassName.endsWith(".IrisWorldPrewarmMixin")) return true;
        // Read the discovered mod file, not a class loader that might not yet see
        // NeoForge's game layer. Do not load Iris classes while mixins are selected.
        // All three hooks are enabled as a unit; their explicit require=1 otherwise
        // makes a renamed or moved injection point a critical transformation error.
        if (worldHooksCompatible == null) {
            try {
                var contents = iris.getFile().getContents();
                worldHooksCompatible = contents.containsFile("net/irisshaders/iris/targets/WorldRenderTargets.class")
                        && contents.containsFile("net/irisshaders/iris/pipeline/transform/WorldShaderTransformer.class")
                        && IrisWorldHookSignatures.matches(contents::readFile);
                if (!worldHooksCompatible) {
                    LOGGER.warn("[TACZ Iris] World renderer hook signatures do not match; skipping the 1.12 hooks.");
                }
            } catch (IOException | RuntimeException | LinkageError failure) {
                worldHooksCompatible = false;
                LOGGER.warn("[TACZ Iris] Cannot inspect the Iris mod file; skipping the 1.12 renderer hooks.", failure);
            }
        }
        LOGGER.info("[TACZ Iris] World renderer hook {}: apply={}", mixinClassName, worldHooksCompatible);
        return worldHooksCompatible;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
