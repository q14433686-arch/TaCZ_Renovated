package com.tacz.guns.block.entity;

import com.mojang.serialization.Codec;
import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.NbtOps;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.*;

class DisplayRackRotationCodecTest {
    @Test
    void byteBufferUsesTheSisterLinesByteArrayNbtFormat() {
        byte[] rotations = {0, 1, 7, 2, 6};
        var encoded = Codec.BYTE_BUFFER.encodeStart(NbtOps.INSTANCE, ByteBuffer.wrap(rotations)).result().orElseThrow();
        assertInstanceOf(ByteArrayTag.class, encoded);
        var decoded = Codec.BYTE_BUFFER.parse(NbtOps.INSTANCE, encoded).result().orElseThrow();
        byte[] actual = new byte[decoded.remaining()];
        decoded.get(actual);
        assertArrayEquals(rotations, actual);
    }
}
