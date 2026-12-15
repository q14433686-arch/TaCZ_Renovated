package com.tacz.guns.resource.network;

import net.minecraft.resources.Identifier;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** Pure framing/codec tests using production implementations and minimal game type stubs. */
public final class GunPackSyncTest {
    public static void main(String[] args) throws Exception {
        framingRoundTrips();
        receiverRejectsBadParts();
        snapshotRoundTrips();
        schemaCompatibility();
        snapshotRejectsMalformedInput();
        boundedOutput();
        System.out.println("Gun-pack sync framing and snapshot tests passed");
    }

    private static void framingRoundTrips() throws Exception {
        byte[] source = new byte[GunPackSync.CHUNK_SIZE * 2 + 111];
        new Random(120).nextBytes(source);
        var parts = GunPackSync.compressAndSplit(source);
        yes(parts.size() >= 3, "incompressible data splits");
        var receiver = new GunPackSync.Receiver();
        for (var part : parts.subList(0, parts.size() - 1)) equal(null, receiver.accept(part), "incomplete part");
        yes(Arrays.equals(source, receiver.accept(parts.getLast())), "gzip round trip");
        bad(() -> receiver.accept(parts.getLast()), "replay after completion");
        receiver.accept(parts.getFirst());
        receiver.clear();
        bad(() -> receiver.accept(parts.get(1)), "clear rejects stale part");
        for (var part : parts.subList(0, parts.size() - 1)) receiver.accept(part);
        yes(Arrays.equals(source, receiver.accept(parts.getLast())), "new transfer after reset");
        byte[] tiny = {1, 2, 3};
        var single = GunPackSync.compressAndSplit(tiny);
        equal(1, single.size(), "one part");
        yes(Arrays.equals(tiny, receiver.accept(single.getFirst())), "single-part transfer");
    }

    private static void receiverRejectsBadParts() throws Exception {
        UUID id = UUID.randomUUID();
        bad(() -> new GunPackSync.Part(id, 0, GunPackSync.MAX_SYNC_SIZE + 1, 1, new byte[1]), "compressed bound");
        bad(() -> new GunPackSync.Part(id, 0, 1, GunPackSync.MAX_SYNC_SIZE + 1, new byte[1]), "uncompressed bound");
        bad(() -> new GunPackSync.Part(id, -1, 1, 1, new byte[1]), "negative index");
        bad(() -> new GunPackSync.Part(id, 1, 1, 1, new byte[1]), "index past end");
        bad(() -> new GunPackSync.Part(id, 0, 2, 1, new byte[1]), "wrong byte count");
        bad(() -> GunPackSync.compressAndSplit(new byte[0]), "empty raw snapshot");
        var one = GunPackSync.compressAndSplit(new byte[]{1, 2, 3}).getFirst();
        var receiver = new GunPackSync.Receiver();
        bad(() -> receiver.accept(new GunPackSync.Part(one.transferId(), 0, one.compressedSize(), 2, one.data())), "inflation exceeds claim");
        bad(() -> receiver.accept(new GunPackSync.Part(one.transferId(), 0, one.compressedSize(), 4, one.data())), "inflation below claim");
        byte[] corrupt = one.data().clone();
        corrupt[corrupt.length - 1] ^= 1;
        bad(() -> receiver.accept(new GunPackSync.Part(one.transferId(), 0, one.compressedSize(), one.uncompressedSize(), corrupt)), "gzip checksum");
        yes(Arrays.equals(new byte[]{1, 2, 3}, receiver.accept(one)), "receiver reusable after invalid gzip");

        byte[] longData = new byte[GunPackSync.CHUNK_SIZE + 100];
        new Random(7).nextBytes(longData);
        var multi = GunPackSync.compressAndSplit(longData);
        receiver.accept(multi.getFirst());
        var second = multi.get(1);
        bad(() -> receiver.accept(new GunPackSync.Part(UUID.randomUUID(), second.index(), second.compressedSize(),
                second.uncompressedSize(), second.data())), "wrong transfer id");
        bad(() -> receiver.accept(second), "inconsistent transfer clears pending state");
        receiver.accept(multi.getFirst());
        bad(() -> receiver.accept(new GunPackSync.Part(second.transferId(), second.index(), second.compressedSize(),
                second.uncompressedSize() + 1, second.data())), "conflicting uncompressed size");
    }

    private static void snapshotRoundTrips() throws Exception {
        var cache = Map.of(DataType.GUN_DATA, Map.of(Identifier.parse("fixture:rifle"), "{\"long\":\"" + "枪🔫".repeat(40_000) + "\"}"),
                DataType.RECIPE_FILTER, Map.of(Identifier.parse("fixture:workbench"), "{\"whitelist\":[]}"),
                DataType.ATTACHMENT_TAGS, Map.<Identifier, String>of());
        byte[] encoded = GunPackSyncCodec.encode(cache);
        equal(cache, GunPackSyncCodec.decode(encoded), "large UTF-8 snapshot");
        var parts = GunPackSync.compressAndSplit(encoded);
        var receiver = new GunPackSync.Receiver();
        byte[] uncompressed = null;
        for (var part : parts) uncompressed = receiver.accept(part);
        equal(cache, GunPackSyncCodec.decode(uncompressed), "codec -> gzip -> codec");
        equal(Map.of(), GunPackSyncCodec.decode(GunPackSyncCodec.encode(Map.of())), "empty map");
    }

    private static void schemaCompatibility() {
        Identifier gun = Identifier.parse("fixture:rifle");
        // Gson's parser intentionally accepts this non-strict syntax; the v1 check is a
        // schema compatibility gate, not a strict RFC JSON validator.
        yes(GunPackSyncSchema.supportsV1(Map.of(DataType.GUN_DATA,
                Map.of(gun, "{builtin_attachments:{scope:'fixture:scope'}}"))), "old builtin format with lenient syntax");
        yes(GunPackSyncSchema.supportsV1(Map.of(DataType.GUN_DATA, Map.of(gun, "{}"))), "no builtins");
        yes(!GunPackSyncSchema.supportsV1(Map.of(DataType.GUN_DATA,
                Map.of(gun, "{builtin_attachments:{scope:['fixture:scope']}}"))), "array-form requires new schema");
        yes(!GunPackSyncSchema.supportsV1(Map.of(DataType.GUN_DATA,
                Map.of(gun, "{builtin_attachments:{scope:{id:'fixture:scope'}}}"))), "object-form requires new schema");
        yes(!GunPackSyncSchema.supportsV1(Map.of(DataType.GUN_DATA,
                Map.of(gun, "{builtin_attachments:[1]}"))), "non-map builtin data is not v1");
        String escapedKey = "builtin" + "\\u005f" + "attachments";
        yes(GunPackSyncSchema.supportsV1(Map.of(DataType.GUN_DATA,
                Map.of(gun, "{\"" + escapedKey + "\":{scope:'fixture:scope'}}"))),
                "escaped key with a legacy value remains v1");
        yes(!GunPackSyncSchema.supportsV1(Map.of(DataType.GUN_DATA,
                Map.of(gun, "{\"" + escapedKey + "\":{scope:['fixture:scope']}}"))),
                "escaped builtin key cannot bypass the v1 schema gate");
        yes(!GunPackSyncSchema.supportsV1(Map.of(DataType.GUN_DATA, Map.of(gun, "[]"))),
                "non-object gun data is not a valid v1 gun definition");
    }

    private static void snapshotRejectsMalformedInput() throws Exception {
        bad(() -> GunPackSyncCodec.decode(new byte[0]), "empty input");
        bad(() -> GunPackSyncCodec.encode(Map.of(DataType.GUN_DATA,
                Map.of(Identifier.parse("fixture:gun"), "\ud800"))), "invalid UTF-16 on write");
        byte[] valid = GunPackSyncCodec.encode(Map.of(DataType.GUN_DATA, Map.of(Identifier.parse("fixture:a"), "{}")));
        bad(() -> GunPackSyncCodec.decode(Arrays.copyOf(valid, valid.length - 1)), "truncated input");
        byte[] trailing = Arrays.copyOf(valid, valid.length + 1);
        bad(() -> GunPackSyncCodec.decode(trailing), "trailing data");
        bad(() -> GunPackSyncCodec.decode(wire(out -> out.writeInt(Integer.MAX_VALUE))), "invalid type count");
        bad(() -> GunPackSyncCodec.decode(wire(out -> { out.writeInt(1); string(out, "MISSING_TYPE"); out.writeInt(0); })), "unknown type");
        bad(() -> GunPackSyncCodec.decode(wire(out -> { out.writeInt(1); string(out, "GUN_DATA"); out.writeInt(Integer.MAX_VALUE); })), "invalid entry count");
        bad(() -> GunPackSyncCodec.decode(wire(out -> {
            out.writeInt(2); string(out, "GUN_DATA"); out.writeInt(0); string(out, "GUN_DATA"); out.writeInt(0);
        })), "duplicate type");
        bad(() -> GunPackSyncCodec.decode(wire(out -> {
            out.writeInt(1); string(out, "GUN_DATA"); out.writeInt(2);
            string(out, "fixture:a"); string(out, "{}"); string(out, "fixture:a"); string(out, "{}");
        })), "duplicate id");
        bad(() -> GunPackSyncCodec.decode(wire(out -> {
            out.writeInt(1); string(out, "GUN_DATA"); out.writeInt(1); string(out, "bad id"); string(out, "{}");
        })), "invalid id");
        bad(() -> GunPackSyncCodec.decode(wire(out -> {
            out.writeInt(1); string(out, "GUN_DATA"); out.writeInt(1); string(out, "fixture:a"); out.writeInt(1); out.writeByte(0xff);
        })), "invalid UTF-8");
        bad(() -> GunPackSyncCodec.decode(wire(out -> { out.writeInt(1); out.writeInt(-1); })), "negative string length");
    }

    private static void boundedOutput() throws Exception {
        var bytes = new ByteArrayOutputStream();
        var bounded = new GunPackSync.BoundedOutputStream(bytes, 3);
        bounded.write(new byte[]{1, 2, 3});
        bad(() -> bounded.write(4), "output limit");
        equal(3, bytes.size(), "excess was not written");
    }
    private static byte[] wire(Writer writer) throws IOException {
        var bytes = new ByteArrayOutputStream();
        try (var out = new DataOutputStream(bytes)) { writer.write(out); }
        return bytes.toByteArray();
    }
    private static void string(DataOutputStream out, String value) throws IOException {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8); out.writeInt(bytes.length); out.write(bytes);
    }
    private static void yes(boolean value, String message) { if (!value) throw new AssertionError(message); }
    private static void equal(Object expected, Object actual, String message) {
        if (!java.util.Objects.equals(expected, actual)) throw new AssertionError(message + ": expected " + expected + ", got " + actual);
    }
    private static void bad(Throwing operation, String message) throws Exception {
        try { operation.run(); throw new AssertionError("expected rejection: " + message); }
        catch (IllegalArgumentException | IOException expected) { }
    }
    @FunctionalInterface private interface Throwing { void run() throws Exception; }
    @FunctionalInterface private interface Writer { void write(DataOutputStream out) throws IOException; }
}
