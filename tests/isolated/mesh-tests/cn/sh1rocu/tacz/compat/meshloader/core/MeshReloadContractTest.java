package cn.sh1rocu.tacz.compat.meshloader.core;

import cn.sh1rocu.tacz.compat.meshloader.MeshFixtures;
import cn.sh1rocu.tacz.compat.meshloader.TaczMeshyIntegration;
import cn.sh1rocu.tacz.compat.meshloader.render.PolyMeshGpuRenderer;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.BufferBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;

import static org.junit.jupiter.api.Assertions.*;

/** Actual reload listener, parse cache and extracted texture methods over synthetic game services. */
class MeshReloadContractTest {
    private static final Identifier GEO = Identifier.parse("test:geo_models/reload.json");
    private static final Identifier TEXTURE = Identifier.parse("test:textures/gun.png");
    private Minecraft.Resources resources;
    private Minecraft.Textures textures;

    @BeforeEach void reset() {
        MeshFixtures.reset();
        PolyMeshSupport.invalidateParseCache();
        JsonParser.TREES.clear();
        resources = Minecraft.getInstance().resources;
        resources.data.clear();
        textures = Minecraft.getInstance().getTextureManager();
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

    private static PolyMesh mesh() {
        return PolyMeshSupport.load(GEO, () -> List.of(new MeshFixtures.Bone("body", false, List.of())))
                .getMeshMap().get("body").get(0);
    }

    private static float firstX(PolyMesh mesh) {
        var buffer = new BufferBuilder(); mesh.writeRaw(buffer, 0); return buffer.vertices.get(0).x;
    }

    private static PreparableReloadListener listener() {
        Map<Identifier, PreparableReloadListener> registered = new LinkedHashMap<>();
        TaczMeshyIntegration.registerReloadListener(registered::put);
        assertEquals(List.of(Identifier.parse("tacz:poly_mesh_parse_cache")), List.copyOf(registered.keySet()));
        return registered.values().iterator().next();
    }

    private static PreparableReloadListener.PreparationBarrier barrier(CompletableFuture<Void> ready) {
        return new PreparableReloadListener.PreparationBarrier() {
            @Override public <T> CompletableFuture<T> wait(T value) { return ready.thenApply(ignored -> value); }
        };
    }

    @Test void reloadInvalidatesBothCachesOnlyAfterBarrierAndOnGameExecutor() {
        JsonParser.TREES.put("old", tree(0)); JsonParser.TREES.put("new", tree(32));
        var oldResource = new Minecraft.Resource("old"); var newResource = new Minecraft.Resource("new");
        resources.data.put(GEO, oldResource);
        var oldMesh = mesh();
        PolyMeshGpuRenderer.touchTexture(TEXTURE);
        PolyMeshGpuRenderer.touchTexture(TEXTURE);
        assertEquals(List.of(TEXTURE), textures.lookups, "same-frame preloads are deduplicated");

        // Explicitly model an ID released by another participant; a normal reload need not evict it.
        textures.release(TEXTURE);
        resources.data.put(GEO, newResource);
        var ready = new CompletableFuture<Void>();
        List<Runnable> gameTasks = new ArrayList<>();
        Executor unusedBackground = command -> fail("listener should not schedule a background task");
        var completion = listener().reload(null, unusedBackground, barrier(ready), gameTasks::add);
        assertFalse(completion.isDone());
        assertSame(oldMesh, mesh());
        ready.complete(null);
        assertEquals(1, gameTasks.size());
        assertFalse(completion.isDone());
        assertSame(oldMesh, mesh());
        gameTasks.remove(0).run();
        assertDoesNotThrow(completion::join);
        var fresh = mesh();
        assertNotSame(oldMesh, fresh);
        assertEquals(0f, firstX(oldMesh), 1e-6f);
        assertEquals(2f, firstX(fresh), 1e-6f);
        assertEquals(1, oldResource.opens.get()); assertEquals(1, newResource.opens.get());

        PolyMeshGpuRenderer.touchTexture(TEXTURE);
        assertEquals(List.of(TEXTURE, TEXTURE), textures.lookups, "reload must forget pre-reload texture touches");
        textures.passOpen = true;
        assertDoesNotThrow(() -> textures.getTexture(TEXTURE), "the synthetic texture was preloaded before drawing");
    }

    @Test void failedPreparationDoesNotInvalidateCachesOrRunGameTask() {
        JsonParser.TREES.put("old", tree(0)); resources.data.put(GEO, new Minecraft.Resource("old"));
        var oldMesh = mesh();
        PolyMeshGpuRenderer.touchTexture(TEXTURE);
        var ready = new CompletableFuture<Void>();
        List<Runnable> gameTasks = new ArrayList<>();
        var completion = listener().reload(null, Runnable::run, barrier(ready), gameTasks::add);
        ready.completeExceptionally(new IllegalStateException("synthetic preparation failure"));
        assertThrows(CompletionException.class, completion::join);
        assertTrue(gameTasks.isEmpty());
        assertSame(oldMesh, mesh());
        PolyMeshGpuRenderer.touchTexture(TEXTURE);
        assertEquals(List.of(TEXTURE), textures.lookups);
    }

    @Test void reloadDoesNotInitializeGpuRendererInFreshJvm() throws Exception {
        String javaCommand = java.nio.file.Path.of(System.getProperty("java.home"), "bin", "java").toString();
        var process = new ProcessBuilder(javaCommand, "-cp", System.getProperty("java.class.path"),
                MeshReloadWithoutRendererProbe.class.getName()).redirectErrorStream(true).start();
        boolean finished = process.waitFor(15, java.util.concurrent.TimeUnit.SECONDS);
        if (!finished) process.destroyForcibly();
        assertTrue(finished, "fresh JVM reload probe timed out");
        String output = new String(process.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        assertEquals(0, process.exitValue(), output);
    }

    @Test void failedTextureTouchCanRetryAndNullIsIgnored() {
        PolyMeshGpuRenderer.touchTexture(null);
        textures.failNext = true;
        PolyMeshGpuRenderer.touchTexture(TEXTURE);
        assertFalse(textures.resident.contains(TEXTURE));
        PolyMeshGpuRenderer.touchTexture(TEXTURE);
        PolyMeshGpuRenderer.touchTexture(TEXTURE);
        assertEquals(List.of(TEXTURE, TEXTURE), textures.lookups);
        assertTrue(textures.resident.contains(TEXTURE));
    }
}
