package com.tacz.guns.mixin.client.iris;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.tacz.guns.compat.iris.IrisCompat;
import com.tacz.guns.compat.iris.IrisWorldPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.function.BiConsumer;

/** Include phase alternatives in Iris' existing format and Vulkan pipeline prewarm. */
@Mixin(targets = "net.irisshaders.iris.pipeline.IrisPipelines", remap = false)
public abstract class IrisWorldPrewarmMixin {
    @ModifyVariable(method = "forEachMapping(Lnet/irisshaders/iris/pipeline/IrisRenderingPipeline;Ljava/util/function/BiConsumer;)V",
            at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 1)
    private static BiConsumer<RenderPipeline, Object> tacz$prewarmBothHandPhases(BiConsumer<RenderPipeline, Object> consumer) {
        return IrisWorldPhase.withAlternates(consumer, pipeline -> pipeline != null
                && "tacz".equals(pipeline.getLocation().getNamespace()) && IrisCompat.ownsHandAssignment(pipeline));
    }
}
