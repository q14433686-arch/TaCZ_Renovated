package cn.sh1rocu.tacz.compat.meshloader.core;

import cn.sh1rocu.tacz.compat.meshloader.MeshFixtures;
import cn.sh1rocu.tacz.compat.meshloader.config.MeshyConfig;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tacz.guns.compat.iris.IrisCompat;
import com.tacz.guns.config.client.RenderConfig;
import net.minecraft.util.LightCoordsUtil;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Actual mesh parsing and CPU vertex emission against synthetic JSON/matrix/consumer fixtures. */
class PolyMeshGeometryContractTest {
    @BeforeEach void reset() { MeshFixtures.reset(); }

    private static float[] position(VertexConsumer.Vertex v) { return new float[]{v.x, v.y, v.z}; }
    private static float[] normal(VertexConsumer.Vertex v) { return new float[]{v.nx, v.ny, v.nz}; }
    private static BufferBuilder raw(PolyMesh mesh) {
        var buffer = new BufferBuilder(); mesh.writeRaw(buffer, 123); return buffer;
    }

    @Test void defaultsKeepFlatNormalsAndOriginalDegenerateTriangleWinding() {
        var builder = new ModConfigSpec.Builder(); MeshyConfig.init(builder);
        for (String name : new String[]{"MeshPolyMirrorReverseWinding", "MeshPolyInvertNormals", "MeshPolyPreferPackNormals"}) {
            assertNotNull(builder.booleans.get(name)); assertFalse(builder.booleans.get(name).get(), name);
        }
        var mesh = MeshFixtures.newTriangle();
        var out = raw(mesh).vertices;
        assertEquals(4, mesh.getVertexCount());
        assertArrayEquals(new float[]{0,0,0}, position(out.get(0)), 1e-6f);
        assertArrayEquals(new float[]{1,0,0}, position(out.get(1)), 1e-6f);
        assertArrayEquals(new float[]{0,-1,0}, position(out.get(2)), 1e-6f);
        assertArrayEquals(position(out.get(2)), position(out.get(3)), 1e-6f);
        for (var vertex : out) { assertArrayEquals(new float[]{0,0,1}, normal(vertex), 1e-6f); assertEquals(123, vertex.light); }
        assertEquals(1f, out.get(0).v); assertEquals(0f, out.get(2).v);
    }

    @Test void windingOptionReversesTheEmittedQuadWithoutChangingTheNormalOrUvs() {
        MeshyConfig.POLY_MIRROR_REVERSE_WINDING.set(true);
        var out = raw(MeshFixtures.newTriangle()).vertices;
        assertArrayEquals(new float[]{0,-1,0}, position(out.get(0)), 1e-6f);
        assertArrayEquals(position(out.get(0)), position(out.get(1)), 1e-6f);
        assertArrayEquals(new float[]{1,0,0}, position(out.get(2)), 1e-6f);
        assertArrayEquals(new float[]{0,0,0}, position(out.get(3)), 1e-6f);
        assertEquals(0f, out.get(0).v); assertEquals(1f, out.get(3).v);
        for (var vertex : out) assertArrayEquals(new float[]{0,0,1}, normal(vertex), 1e-6f);
    }

    @Test void smoothNormalsAndInversionMatchCpuAndGpuVertexEmission() {
        MeshyConfig.POLY_PREFER_PACK_NORMALS.set(true);
        MeshyConfig.POLY_INVERT_NORMALS.set(true);
        var mesh = MeshFixtures.newTriangle();
        var gpu = raw(mesh).vertices;
        var cpu = new VertexConsumer();
        mesh.compile(new PoseStack().last(), cpu, 456, 7, 1, 1, 1, 1);
        assertEquals(gpu.size(), cpu.vertices.size());
        assertArrayEquals(new float[]{-1,0,0}, normal(gpu.get(0)), 1e-6f);
        assertArrayEquals(new float[]{0,1,0}, normal(gpu.get(1)), 1e-6f);
        assertArrayEquals(new float[]{0,0,1}, normal(gpu.get(2)), 1e-6f);
        for (int i=0; i<gpu.size(); i++) {
            assertArrayEquals(position(gpu.get(i)), position(cpu.vertices.get(i)), 1e-6f);
            assertArrayEquals(normal(gpu.get(i)), normal(cpu.vertices.get(i)), 1e-6f);
            assertEquals(456, cpu.vertices.get(i).light); assertEquals(7, cpu.vertices.get(i).overlay);
        }
    }

    @Test void unavailableOrInvalidPackNormalsFallBackToTheFlatFace() {
        MeshyConfig.POLY_PREFER_PACK_NORMALS.set(true);
        var source = MeshFixtures.mesh(new float[][]{{0,0,0}, {16,0,0}, {0,16,0}},
                new float[][]{{0,0,0}, {Float.NaN,0,0}},
                new int[][]{{0,0,0}, {1,1,1}, {2,99,2}});
        var out = raw(new PolyMesh(source, 16, 16, new float[]{0,0,0})).vertices;
        for (var vertex : out) assertArrayEquals(new float[]{0,0,1}, normal(vertex), 1e-6f);
    }

    @Test void degenerateFacesNeverUseZeroOrNonfiniteFallbackNormals() {
        var source = MeshFixtures.mesh(new float[][]{{0,0,0}, {8,0,0}, {16,0,0}},
                new float[][]{{0,0,0}, {0,0,2}, {Float.POSITIVE_INFINITY,0,0}},
                new int[][]{{0,0,0}, {1,1,1}, {2,2,2}});
        var out = raw(new PolyMesh(source, 16, 16, new float[]{0,0,0})).vertices;
        assertArrayEquals(new float[]{0,-1,0}, normal(out.get(0)), 1e-6f);
        assertArrayEquals(new float[]{0,0,2}, normal(out.get(1)), 1e-6f);
        assertArrayEquals(new float[]{0,-1,0}, normal(out.get(2)), 1e-6f);
    }

    @Test void meshSettingsAreCapturedAtConstructionAndFailClosedWhenUnavailable() {
        var original = MeshFixtures.newTriangle();
        MeshyConfig.POLY_PREFER_PACK_NORMALS.set(true);
        var changed = MeshFixtures.newTriangle();
        assertArrayEquals(new float[]{0,0,1}, normal(raw(original).vertices.get(0)), 1e-6f);
        assertArrayEquals(new float[]{1,0,0}, normal(raw(changed).vertices.get(0)), 1e-6f);
        MeshyConfig.POLY_PREFER_PACK_NORMALS.fail = true;
        MeshyConfig.POLY_MIRROR_REVERSE_WINDING = null;
        assertArrayEquals(new float[]{0,0,1}, normal(raw(MeshFixtures.newTriangle()).vertices.get(0)), 1e-6f);
    }

    @Test void cpuSnapshotsApplyTheOptInSkyPolicyIncludingInheritedBones() {
        var model = MeshFixtures.model(true, true);
        int light = LightCoordsUtil.pack(3, 5);
        assertTrue(model.isIlluminatedBone("glass_translucent"));
        var defaultSnapshot = model.capture(new PoseStack(), light);
        var defaultOut = new VertexConsumer(); defaultSnapshot.writeCutout(defaultOut, 0);
        assertEquals(0xF000F0, defaultOut.vertices.get(0).light);
        RenderConfig.ILLUMINATED_REAL_SKY.set(true); // no shader pack: still full bright
        var noPack = new VertexConsumer(); model.capture(new PoseStack(), light).writeCutout(noPack, 0);
        assertEquals(0xF000F0, noPack.vertices.get(0).light);
        IrisCompat.pack = true;
        var withPack = new VertexConsumer(); model.capture(new PoseStack(), light).writeTranslucent(withPack, 0);
        assertEquals(LightCoordsUtil.pack(15, 5), withPack.vertices.get(0).light);
        var subtree = new VertexConsumer(); model.captureSubtree("glass_translucent", new PoseStack(), light, true).writeTranslucent(subtree, 0);
        assertEquals(LightCoordsUtil.pack(15, 5), subtree.vertices.get(0).light);
        var unlit = new VertexConsumer(); MeshFixtures.model(false, false).capture(new PoseStack(), light).writeCutout(unlit, 0);
        assertEquals(light, unlit.vertices.get(0).light);
    }
}
