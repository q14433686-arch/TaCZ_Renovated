package cn.sh1rocu.tacz.compat.meshloader;

import cn.sh1rocu.tacz.compat.meshloader.api.IPolyMeshBone;
import cn.sh1rocu.tacz.compat.meshloader.config.MeshyConfig;
import cn.sh1rocu.tacz.compat.meshloader.core.PolyMesh;
import cn.sh1rocu.tacz.compat.meshloader.core.PolyMeshModel;
import cn.sh1rocu.tacz.compat.meshloader.render.PolyMeshGpuRenderer;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.tacz.guns.client.render.scope.ScopeBodyRenderTypes;
import com.tacz.guns.compat.iris.IrisCompat;
import com.tacz.guns.config.client.RenderConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;
import java.util.Map;

/** Synthetic JSON and bones; no resource manager, JOML or game renderer is used here. */
public final class MeshFixtures {
    private MeshFixtures() {}

    public static void reset() {
        MeshyConfig.init(new ModConfigSpec.Builder());
        RenderConfig.ILLUMINATED_REAL_SKY = new ModConfigSpec.BooleanValue(false);
        RenderConfig.RECOIL_DEBUG = new ModConfigSpec.BooleanValue(false);
        IrisCompat.pack = false;
        ScopeBodyRenderTypes.ready = false;
        ScopeBodyRenderTypes.calls = 0;
        PolyMeshGpuRenderer.reset();
    }

    public static JsonObject mesh(float[][] positions, float[][] normals, int[][] vertices) {
        JsonObject mesh = new JsonObject();
        mesh.addProperty("normalized_uvs", true);
        mesh.add("positions", array(positions));
        mesh.add("normals", array(normals));
        mesh.add("uvs", array(new float[][]{{0, 0}, {1, 0}, {0, 1}, {1, 1}}));
        JsonArray face = new JsonArray();
        for (int[] vertex : vertices) {
            JsonArray tuple = new JsonArray();
            for (int value : vertex) tuple.add(value);
            face.add(tuple);
        }
        JsonArray faces = new JsonArray(); faces.add(face); mesh.add("polys", faces);
        return mesh;
    }

    private static JsonArray array(float[][] values) {
        JsonArray array = new JsonArray();
        for (float[] value : values) {
            JsonArray row = new JsonArray();
            for (float component : value) row.add(component);
            array.add(row);
        }
        return array;
    }

    public static JsonObject triangle() {
        return mesh(new float[][]{{0,0,0}, {16,0,0}, {0,16,0}},
                new float[][]{{1,0,0}, {0,1,0}, {0,0,-1}},
                new int[][]{{0,0,0}, {1,1,1}, {2,2,2}});
    }

    public static PolyMesh newTriangle() { return new PolyMesh(triangle(), 16, 16, new float[]{0,0,0}); }

    public record Bone(String getName, boolean isIlluminated, List<Bone> getChildren) implements IPolyMeshBone {
        @Override public float getPivotX(){return 0;} @Override public float getPivotY(){return 0;}
        @Override public float getPivotZ(){return 0;} @Override public float getRotX(){return 0;}
        @Override public float getRotY(){return 0;} @Override public float getRotZ(){return 0;}
        @Override public boolean isVisible(){return true;}
    }

    public static PolyMeshModel model(boolean illuminatedRoot, boolean translucent) {
        var mesh = newTriangle();
        var child = new Bone("glass_translucent", false, List.of());
        var root = new Bone("body", illuminatedRoot, translucent ? List.of(child) : List.of());
        var meshes = translucent ? Map.of("body", List.of(mesh), "glass_translucent", List.of(mesh))
                : Map.of("body", List.of(mesh));
        return new PolyMeshModel(root, meshes);
    }
}
