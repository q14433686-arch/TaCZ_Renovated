package com.tacz.guns.resource.network;

import net.minecraft.resources.Identifier;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import io.netty.buffer.MultiBufferOutputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * Inner snapshot format for the new NeoForge channel. It intentionally does not reuse Fabric's
 * ordinal wire format or reinterpret the established NeoForge legacy payload.
 */
public final class GunPackSyncCodec {
    private static final int MAX_NAME_BYTES = 128;
    private static final int MAX_ID_BYTES = 32767 * 3;
    private static final int MAX_ENTRIES = 200_000;

    private GunPackSyncCodec() {}

    public static byte[] encode(Map<DataType, Map<Identifier, String>> cache) throws IOException {
        var output = new ByteArrayOutputStream();
        var bounded = new MultiBufferOutputStream(output, GunPackSync.MAX_SYNC_SIZE);
        try (var data = new DataOutputStream(bounded)) {
            if (cache.size() > DataType.values().length) throw new IOException("Too many data types");
            data.writeInt(cache.size());
            int total = 0;
            for (var type : cache.entrySet()) {
                writeString(data, bounded, type.getKey().name(), MAX_NAME_BYTES);
                Map<Identifier, String> entries = type.getValue();
                if (entries.size() > MAX_ENTRIES - total) throw new IOException("Too many gun-pack entries");
                total += entries.size();
                data.writeInt(entries.size());
                for (var entry : entries.entrySet()) {
                    writeString(data, bounded, entry.getKey().toString(), MAX_ID_BYTES);
                    writeString(data, bounded, entry.getValue(), GunPackSync.MAX_SYNC_SIZE);
                }
            }
        }
        return output.toByteArray();
    }

    public static Map<DataType, Map<Identifier, String>> decode(byte[] bytes) throws IOException {
        if (bytes.length <= 0 || bytes.length > GunPackSync.MAX_SYNC_SIZE) throw new IOException("Invalid snapshot length");
        try (var input = new DataInputStream(new ByteArrayInputStream(bytes))) {
            int types = input.readInt();
            if (types < 0 || types > DataType.values().length) throw new IOException("Invalid data type count");
            var result = new EnumMap<DataType, Map<Identifier, String>>(DataType.class);
            int total = 0;
            for (int i = 0; i < types; i++) {
                DataType type;
                try { type = DataType.valueOf(readString(input, MAX_NAME_BYTES)); }
                catch (IllegalArgumentException e) { throw new IOException("Unknown gun-pack data type", e); }
                int count = input.readInt();
                if (count < 0 || count > MAX_ENTRIES - total || count > input.available() / 8) {
                    throw new IOException("Invalid gun-pack entry count");
                }
                total += count;
                Map<Identifier, String> entries = new HashMap<>();
                for (int j = 0; j < count; j++) {
                    Identifier id = Identifier.tryParse(readString(input, MAX_ID_BYTES));
                    if (id == null) throw new IOException("Invalid gun-pack resource ID");
                    String json = readString(input, GunPackSync.MAX_SYNC_SIZE);
                    if (entries.putIfAbsent(id, json) != null) throw new IOException("Duplicate gun-pack resource: " + id);
                }
                if (result.putIfAbsent(type, Map.copyOf(entries)) != null) throw new IOException("Duplicate gun-pack data type: " + type);
            }
            if (input.available() != 0) throw new IOException("Trailing gun-pack snapshot data");
            return Map.copyOf(result);
        } catch (EOFException e) {
            throw new IOException("Truncated gun-pack snapshot", e);
        }
    }

    private static void writeString(DataOutputStream out, MultiBufferOutputStream bounded, String value, int max) throws IOException {
        // Count first: String#getBytes could otherwise allocate three times the snapshot cap
        // before the bounded output stream has a chance to reject the write.
        int limit = Math.min(max, bounded.remaining() - Integer.BYTES);
        int size = utf8Length(value, limit);
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        out.writeInt(size);
        out.write(bytes);
    }

    private static int utf8Length(String value, int max) throws IOException {
        int size = 0;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            int add;
            if (c <= 0x7f) add = 1;
            else if (c <= 0x7ff) add = 2;
            else if (Character.isHighSurrogate(c)) {
                if (i + 1 >= value.length() || !Character.isLowSurrogate(value.charAt(++i))) {
                    throw new IOException("Invalid UTF-16 in gun-pack string");
                }
                add = 4;
            } else if (Character.isLowSurrogate(c)) {
                throw new IOException("Invalid UTF-16 in gun-pack string");
            } else add = 3;
            if (add > max - size) throw new IOException("Gun-pack string exceeds limit");
            size += add;
        }
        if (size > max) throw new IOException("Gun-pack string exceeds limit");
        return size;
    }

    private static String readString(DataInputStream input, int max) throws IOException {
        int size = input.readInt();
        if (size < 0 || size > max || size > input.available()) throw new IOException("Invalid gun-pack string length");
        byte[] bytes = input.readNBytes(size);
        try {
            return StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT).decode(ByteBuffer.wrap(bytes)).toString();
        } catch (CharacterCodingException e) {
            throw new IOException("Invalid UTF-8 in gun-pack snapshot", e);
        }
    }
}
