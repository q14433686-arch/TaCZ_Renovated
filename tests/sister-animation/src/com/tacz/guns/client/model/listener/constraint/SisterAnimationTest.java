package com.tacz.guns.client.model.listener.constraint;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tacz.guns.api.client.animation.Animations;
import com.tacz.guns.api.client.animation.ObjectAnimation;
import com.tacz.guns.client.model.bedrock.BedrockCube;
import com.tacz.guns.client.model.bedrock.BedrockCubeBox;
import com.tacz.guns.client.model.bedrock.BedrockCubePerFace;
import com.tacz.guns.client.resource.pojo.animation.bedrock.BedrockAnimationFile;
import com.tacz.guns.client.resource.pojo.animation.bedrock.SoundEffectKeyframes;
import com.tacz.guns.client.resource.pojo.model.FaceUVsItem;
import com.tacz.guns.client.resource.serialize.SoundEffectKeyframesSerializer;
import com.tacz.guns.util.math.MathUtil;

import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/** Production animation/model classes with actual Minecraft math and codecs, no game window. */
public final class SisterAnimationTest {
    public static void main(String[] args) {
        rotationLimits();
        soundKeyframes();
        omittedFaces();
        System.out.println("Sister animation and face geometry regression tests passed");
    }

    private static void rotationLimits() {
        var object = new ConstraintObject();
        var listener = new ConstraintRotateListener(object);
        listener.update(new float[]{radians(-10), radians(20), radians(-30)}, false);
        near(10, object.rotationConstraint.x());
        near(20, object.rotationConstraint.y());
        near(30, object.rotationConstraint.z());
        listener.update(new float[]{radians(-5), radians(-40), 0}, true);
        near(10, object.rotationConstraint.x());
        near(40, object.rotationConstraint.y());
        near(30, object.rotationConstraint.z());
        listener.update(MathUtil.toQuaternion(radians(-10), 0, 0), false);
        near(10, object.rotationConstraint.x());
        near(0, object.rotationConstraint.y());
        near(0, object.rotationConstraint.z());
    }

    private static void soundKeyframes() {
        Gson gson = new GsonBuilder().registerTypeAdapter(SoundEffectKeyframes.class,
                new SoundEffectKeyframesSerializer()).create();
        var file = gson.fromJson("""
                {"animations": {
                  "absent": {},
                  "empty": {"sound_effects": {}},
                  "invalid": {"sound_effects": {"1.0": {"effect": "bad id"}}},
                  "valid": {"sound_effects": {"2.5": {"effect": "fixture:shot"}}}
                }}
                """, BedrockAnimationFile.class);
        Map<String, ObjectAnimation> result = Animations.createAnimationFromBedrock(file).stream()
                .collect(Collectors.toMap(animation -> animation.name, animation -> animation));
        yes(result.size() == 4, "all animations load");
        yes(result.get("absent").getSoundChannel() == null, "absent sound channel");
        yes(result.get("empty").getSoundChannel() == null, "empty map does not create channel");
        yes(result.get("invalid").getSoundChannel() == null, "invalid sound id does not create channel");
        yes(result.get("valid").getSoundChannel() != null, "valid channel retained");
        near(2.5, result.get("valid").getMaxEndTimeS());
    }

    private static void omittedFaces() {
        var one = new BedrockCubePerFace(20, 3, -111, 4, 2, 1, 0, 64, 64, FaceUVsItem.singleSouthFace());
        yes(one.getPolygons().length == 6 && Arrays.stream(one.getPolygons()).allMatch(p -> p != null),
                "six non-null slots preserved");
        yes(Arrays.stream(one.getPolygons()).filter(p -> p.isPresent()).count() == 1, "one present face");
        yes(vertexCount(one) == 4, "omit missing face vertices on submission");
        var box = new BedrockCubeBox(0, 0, 0, 0, 0, 4, 2, 1, 0, false, 64, 64);
        yes(Arrays.stream(box.getPolygons()).allMatch(p -> p.isPresent()), "box faces remain present");
        yes(vertexCount(box) == 24, "box still submits six quads");
        // Zero-sized UV does not mean an undeclared face; geometry must remain.
        var zeroUv = new Gson().fromJson("{\"south\":{\"uv\":[0,0],\"uv_size\":[0,0]}}", FaceUVsItem.class);
        var realFace = new BedrockCubePerFace(1, 2, 3, 4, 2, 1, 0, 64, 64, zeroUv);
        yes(Arrays.stream(realFace.getPolygons()).filter(p -> p.isPresent()).count() == 1, "zero UV remains present");
        yes(vertexCount(realFace) == 4, "zero UV quad is submitted");
    }

    private static int vertexCount(BedrockCube cube) {
        var count = new AtomicInteger();
        var consumer = (VertexConsumer) Proxy.newProxyInstance(VertexConsumer.class.getClassLoader(),
                new Class<?>[]{VertexConsumer.class}, (proxy, method, args) -> {
                    if (method.getName().equals("addVertex") && args.length == 3) count.incrementAndGet();
                    return method.getReturnType() == void.class ? null : proxy;
                });
        cube.compile(new PoseStack().last(), consumer, 0, 0, 1, 1, 1, 1);
        return count.get();
    }

    private static float radians(double degrees) { return (float) Math.toRadians(degrees); }
    private static void near(double expected, double actual) {
        if (Math.abs(expected - actual) > 0.0001) throw new AssertionError(expected + " != " + actual);
    }
    private static void yes(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
