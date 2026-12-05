package net.minecraft.client.resources.model.geometry;

import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import org.joml.Vector3f;

/** API-shaped model fixture; mutable vectors deliberately expose shallow-copy mistakes. */
public record BakedQuad(Vector3f position0, Vector3f position1, Vector3f position2, Vector3f position3,
                        long packedUV0, long packedUV1, long packedUV2, long packedUV3,
                        Direction direction, MaterialInfo materialInfo) {
    public Vector3f position(int i) {
        return switch (i) { case 0 -> position0; case 1 -> position1; case 2 -> position2; case 3 -> position3; default -> throw new IndexOutOfBoundsException(i); };
    }
    public long packedUV(int i) {
        return switch (i) { case 0 -> packedUV0; case 1 -> packedUV1; case 2 -> packedUV2; case 3 -> packedUV3; default -> throw new IndexOutOfBoundsException(i); };
    }
    public record Sprite(Identifier atlasLocation) {}
    public record MaterialInfo(int lightEmission, boolean isTinted, Sprite sprite) {}
}
