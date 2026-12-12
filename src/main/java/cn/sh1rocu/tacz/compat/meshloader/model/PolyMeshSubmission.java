package cn.sh1rocu.tacz.compat.meshloader.model;

import cn.sh1rocu.tacz.compat.meshloader.core.PolyMeshSnapshot;
import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.client.render.scope.ScopeBodyRenderTypes;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

/** Collector path for frozen mesh geometry; translucent geometry retains its existing material. */
final class PolyMeshSubmission {
    private PolyMeshSubmission() {}

    static void submit(PolyMeshSnapshot snapshot, SubmitNodeCollector collector, Identifier texture,
                       int overlay, boolean firstPerson) {
        if (snapshot.isEmpty()) {
            return;
        }
        RenderType cutout = RenderTypes.entityCutout(texture);
        if (firstPerson) {
            cutout = ScopeBodyRenderTypes.clipForViewmodel(cutout, texture, true);
        }
        collector.submitCustomGeometry(new PoseStack(), cutout,
                (entryPose, consumer) -> snapshot.writeCutout(consumer, overlay));
        if (snapshot.hasTranslucent()) {
            collector.submitCustomGeometry(new PoseStack(), RenderTypes.entityTranslucent(texture),
                    (entryPose, consumer) -> snapshot.writeTranslucent(consumer, overlay));
        }
    }
}
