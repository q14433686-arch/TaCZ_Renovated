package cn.sh1rocu.tacz.compat.meshloader.core;

import cn.sh1rocu.tacz.compat.meshloader.MeshFixtures;
import cn.sh1rocu.tacz.compat.meshloader.config.MeshyConfig;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

/** Production parse cache over a synthetic resource manager and prebuilt JSON trees. */
class PolyMeshCacheContractTest {
    private static final Identifier GEO = Identifier.parse("test:geo_models/example.json");
    private Minecraft.Resources resources;

    @BeforeEach void reset() {
        MeshFixtures.reset();
        PolyMeshSupport.invalidateParseCache();
        JsonParser.TREES.clear();
        resources = Minecraft.getInstance().resources;
        resources.data.clear();
    }

    private static JsonObject tree(float x) {
        var mesh = MeshFixtures.mesh(new float[][]{{x,0,0}, {x+16,0,0}, {x,16,0}},
                new float[][]{{1,0,0}, {1,0,0}, {1,0,0}},
                new int[][]{{0,0,0}, {1,1,1}, {2,2,2}});
        var bone = new JsonObject(); bone.addProperty("name", "body"); bone.add("poly_mesh", mesh);
        var bones = new JsonArray(); bones.add(bone);
        var description = new JsonObject(); description.addProperty("texture_width", 16); description.addProperty("texture_height", 16);
        var geometry = new JsonObject(); geometry.add("description", description); geometry.add("bones", bones);
        var geometries = new JsonArray(); geometries.add(geometry);
        var root = new JsonObject(); root.add("minecraft:geometry", geometries);
        return root;
    }

    private static PolyMeshModel load() {
        return PolyMeshSupport.load(GEO, () -> List.of(new MeshFixtures.Bone("body", false, List.of())));
    }

    private static PolyMesh mesh(PolyMeshModel model) { return model.getMeshMap().get("body").get(0); }
    private static BufferBuilder raw(PolyMesh mesh) { var b = new BufferBuilder(); mesh.writeRaw(b, 0); return b; }

    @Test void cacheSamplesSettingsUntilInvalidatedThenBuildsFreshMesh() {
        JsonParser.TREES.put("first", tree(0));
        var resource = new Minecraft.Resource("first"); resources.data.put(GEO, resource);
        var original = mesh(load());
        assertArrayEquals(new float[]{0,0,1}, normal(original), 1e-6f);
        MeshyConfig.POLY_PREFER_PACK_NORMALS.set(true);
        assertSame(original, mesh(load()));
        assertEquals(1, resource.opens.get());
        PolyMeshSupport.invalidateParseCache();
        var refreshed = mesh(load());
        assertNotSame(original, refreshed);
        assertArrayEquals(new float[]{1,0,0}, normal(refreshed), 1e-6f);
        assertArrayEquals(new float[]{0,0,1}, normal(original), 1e-6f, "in-flight snapshots retain their geometry");
        assertEquals(2, resource.opens.get());
    }

    private static float[] normal(PolyMesh mesh) {
        var v = raw(mesh).vertices.get(0); return new float[]{v.nx, v.ny, v.nz};
    }

    @Test void invalidationLetsAnInflightOldParseFinishWithoutPoisoningTheNewCache() throws Exception {
        JsonParser.TREES.put("old", tree(0)); JsonParser.TREES.put("new", tree(32));
        var oldResource = new Minecraft.Resource("old");
        oldResource.started = new CountDownLatch(1); oldResource.proceed = new CountDownLatch(1);
        var newResource = new Minecraft.Resource("new");
        resources.data.put(GEO, oldResource);
        try (var pool = Executors.newSingleThreadExecutor()) {
            var old = pool.submit(PolyMeshCacheContractTest::load);
            try {
                assertTrue(oldResource.started.await(5, TimeUnit.SECONDS));
                PolyMeshSupport.invalidateParseCache();
                resources.data.put(GEO, newResource);
                var fresh = mesh(load());
                assertEquals(2f, raw(fresh).vertices.get(0).x, 1e-6f);
                oldResource.proceed.countDown();
                var previous = mesh(old.get(5, TimeUnit.SECONDS));
                assertEquals(0f, raw(previous).vertices.get(0).x, 1e-6f);
                assertNotSame(previous, fresh);
                assertSame(fresh, mesh(load()));
                assertEquals(1, oldResource.opens.get()); assertEquals(1, newResource.opens.get());
            } finally {
                oldResource.proceed.countDown();
            }
        }
    }

    @Test void missingResourceIsNotCachedAndLogDedupResetsOnInvalidation() {
        assertNull(load());
        assertTrue(PolyMeshSupport.markGeoLogged(GEO)); assertFalse(PolyMeshSupport.markGeoLogged(GEO));
        JsonParser.TREES.put("late", tree(0)); resources.data.put(GEO, new Minecraft.Resource("late"));
        assertNotNull(load());
        PolyMeshSupport.invalidateParseCache();
        assertTrue(PolyMeshSupport.markGeoLogged(GEO));
        assertEquals(Identifier.parse("test:geo_models/example.json"),
                PolyMeshSupport.toGeoPath(Identifier.parse("test:example")));
    }
}
