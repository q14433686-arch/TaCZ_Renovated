package com.tacz.guns.mixin.compat.jei;

import com.tacz.guns.client.compat.RecipeViewerReloadBridge;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 抓住 JEI 自己的「安全重建插件」入口，而不是伪造一次配方同步网络事件。
 *
 * <p>26.2 的 JEI 在 {@code ClientLifecycleHandler#getReloadListener()} 返回一个
 * {@link ResourceManagerReloadListener}：它在客户端主线程上停/启 JEI，且内部已做运行状态检查。
 * 只捕获这个返回值即可，既不链接 JEI 实现类（{@code @Pseudo} + {@code require = 0}，
 * JEI 缺席时静默跳过），也不持有任何连接期状态。</p>
 */
@Pseudo
@Mixin(targets = "mezz.jei.neoforge.startup.ClientLifecycleHandler", remap = false)
public abstract class JeiClientLifecycleHandlerMixin {
    @Inject(method = "getReloadListener()Lnet/minecraft/server/packs/resources/ResourceManagerReloadListener;",
            at = @At("RETURN"), require = 0, remap = false)
    private void tacz$captureReloadListener(CallbackInfoReturnable<ResourceManagerReloadListener> cir) {
        RecipeViewerReloadBridge.setJeiReloadListener(cir.getReturnValue());
    }
}
