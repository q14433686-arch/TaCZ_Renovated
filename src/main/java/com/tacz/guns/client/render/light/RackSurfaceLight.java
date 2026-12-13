package com.tacz.guns.client.render.light;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tacz.guns.client.render.FlashMaterials;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/** The rack frame is a chunk model, not the block entity that submits its contents. Snapshot
 * the selected multipart model, its real UV/alpha and dye during world extraction. */
public final class RackSurfaceLight {
    private static final Direction[] SIDES = Direction.values();
    private record Vertex(float x, float y, float z, float u, float v) {}
    private record Face(Direction direction, int color, List<Vertex> vertices) {}
    private record Batch(Identifier atlas, List<Face> faces) {}
    public static final class Snapshot {
        private final List<Batch> batches;
        private Snapshot(List<Batch> batches) { this.batches = List.copyOf(batches); }
    }
    private static final Snapshot EMPTY = new Snapshot(List.of());

    /** BakedQuad is a record, but its Vector3fc references can still point at mutable vectors.
     * Freeze positions and UVs rather than keeping the model's quad or sprite alive. */
    private static Face freeze(BakedQuad quad, int color) {
        var vertices = new ArrayList<Vertex>(4);
        for (int i = 0; i < 4; ++i) {
            var p = quad.position(i);
            long uv = quad.packedUV(i);
            vertices.add(new Vertex(p.x(), p.y(), p.z(), UVPair.unpackU(uv), UVPair.unpackV(uv)));
        }
        return new Face(quad.direction(), color, List.copyOf(vertices));
    }

    public static Snapshot extract(WorldFlashFrame.Sampler sampler, BlockState state, BlockPos pos, int dye, Vec3 camera) {
        if (!sampler.admitRack(pos)) return EMPTY;
        var parts = new ArrayList<BlockStateModelPart>();
        var model = Minecraft.getInstance().getModelManager().getBlockStateModelSet().get(state);
        model.collectParts(RandomSource.create(state.getSeed(pos)), parts);
        var batches = new HashMap<Identifier, List<Face>>();
        int remaining = 256;
        scan: for (var part : parts) for (int i = 0; i <= SIDES.length; i++) {
            for (var quad : part.getQuads(i == SIDES.length ? null : SIDES[i])) {
                if (--remaining < 0) break scan;
                if (quad.materialInfo().lightEmission() == 15) continue;
                var a=quad.position0(); var c=quad.position2();
                var p = new Vec3(pos.getX()+(a.x()+c.x())*.5, pos.getY()+(a.y()+c.y())*.5, pos.getZ()+(a.z()+c.z())*.5);
                var face = quad.direction();
                if ((camera.x-p.x)*face.getStepX()+(camera.y-p.y)*face.getStepY()+(camera.z-p.z)*face.getStepZ() <= 0) continue;
                var air = pos.relative(face);
                float ambient = 1 - .65f * sampler.level.getMaxLocalRawBrightness(air) / 15f;
                int rgb = sampler.reflectedColor(p, face, pos, ambient);
                if (rgb == 0) continue;
                int color = ARGB.multiply(0xff000000 | rgb, quad.materialInfo().isTinted() ? 0xff000000 | dye : -1);
                batches.computeIfAbsent(quad.materialInfo().sprite().atlasLocation(), k -> new ArrayList<>()).add(freeze(quad, color));
            }
        }
        var result = new ArrayList<Batch>(batches.size());
        for (var batch : batches.entrySet()) result.add(new Batch(batch.getKey(), List.copyOf(batch.getValue())));
        return new Snapshot(result);
    }

    public static void submit(Snapshot snapshot, WorldFlashFrame frame, PoseStack pose, SubmitNodeCollector out) {
        for (var batch : snapshot.batches) {
            out.submitCustomGeometry(pose, FlashMaterials.surface(batch.atlas), (entry, vertices) -> {
                if (!frame.isCurrent()) return;
                for (var face : batch.faces) {
                    var side = face.direction;
                    var lifted = entry.copy();
                    lifted.pose().translate(.006f*side.getStepX(), .006f*side.getStepY(), .006f*side.getStepZ());
                    for (var v : face.vertices) vertex(lifted, vertices, side, face.color, v);
                }
            });
        }
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, Direction side, int color, Vertex vertex) {
        out.addVertex(pose.pose(), vertex.x, vertex.y, vertex.z)
                .setColor(color).setUv(vertex.u, vertex.v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, side.getStepX(), side.getStepY(), side.getStepZ());
    }
    private RackSurfaceLight() {}
}
