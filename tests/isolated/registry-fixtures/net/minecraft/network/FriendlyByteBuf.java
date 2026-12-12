package net.minecraft.network;

import net.minecraft.resources.Identifier;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Small byte buffer for extracted decoder tests; not Minecraft's actual codec. */
public class FriendlyByteBuf {
    private final List<Integer> bytes = new ArrayList<>();
    private int reader;

    public int readableBytes() { return bytes.size() - reader; }

    private int readByte() {
        if (reader >= bytes.size()) throw new IndexOutOfBoundsException("buffer exhausted");
        return bytes.get(reader++);
    }

    public void writeInt(int value) {
        for (int shift = 24; shift >= 0; shift -= 8) bytes.add((value >>> shift) & 0xff);
    }

    public int readInt() {
        int value = 0;
        for (int i = 0; i < 4; i++) value = (value << 8) | readByte();
        return value;
    }

    public void writeVarInt(int value) {
        do {
            int part = value & 0x7f;
            value >>>= 7;
            bytes.add(value == 0 ? part : part | 0x80);
        } while (value != 0);
    }

    public int readVarInt() {
        int result = 0;
        for (int i = 0; i < 5; i++) {
            int part = readByte();
            result |= (part & 0x7f) << (7 * i);
            if ((part & 0x80) == 0) return result;
        }
        throw new IllegalArgumentException("VarInt is too long");
    }

    public void writeIdentifier(Identifier id) {
        byte[] encoded = id.toString().getBytes(StandardCharsets.UTF_8);
        writeVarInt(encoded.length);
        for (byte value : encoded) bytes.add(value & 0xff);
    }

    public Identifier readIdentifier() {
        int length = readVarInt();
        if (length < 0 || length > readableBytes()) throw new IndexOutOfBoundsException("invalid identifier length");
        byte[] encoded = new byte[length];
        for (int i = 0; i < length; i++) encoded[i] = (byte) readByte();
        return Identifier.parse(new String(encoded, StandardCharsets.UTF_8));
    }
}
