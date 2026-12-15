package com.tacz.guns.network.message;

import com.tacz.guns.resource.network.DataType;
import com.tacz.guns.resource.network.GunPackSync;
import com.tacz.guns.resource.network.GunPackSyncCodec;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;

import java.util.LinkedHashMap;
import java.util.Map;

/** Real Minecraft/Netty payload codecs, without loading a client or server. */
public final class GunPackWireTest {
    public static void main(String[] args) throws Exception {
        Identifier id = Identifier.parse("fixture:gun");
        var small = Map.of(DataType.GUN_DATA, Map.of(id, "{\"builtin_attachments\":{\"scope\":\"fixture:scope\"}}"));
        var snapshot = GunPackSyncSnapshot.prepare(small);
        yes(snapshot.legacyV1() != null, "small cache supports legacy");
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            // The legacy channel uses NBT-encoded DataType names, not Fabric ordinals.
            ServerMessageSyncGunPack.STREAM_CODEC.encode(buffer, snapshot.legacyV1());
            equal(small, ServerMessageSyncGunPack.STREAM_CODEC.decode(buffer).getCache(), "legacy wire round trip");
            var receiver = new GunPackSync.Receiver();
            byte[] decoded = null;
            for (var message : snapshot.v2Parts()) {
                buffer.clear();
                ServerMessageSyncGunPackPartV2.STREAM_CODEC.encode(buffer, message);
                var part = ServerMessageSyncGunPackPartV2.STREAM_CODEC.decode(buffer).part();
                decoded = receiver.accept(part);
            }
            equal(small, GunPackSyncCodec.decode(decoded), "new packet codecs and inner snapshot");

            String longJson = "{\"fixture\":\"" + "x".repeat(32768) + "\"}";
            var longEntry = GunPackSyncSnapshot.prepare(Map.of(DataType.GUN_DATA, Map.of(id, longJson)));
            yes(longEntry.legacyV1() == null, "legacy 32767-character bound");
            receiver.clear();
            for (var message : longEntry.v2Parts()) {
                buffer.clear();
                ServerMessageSyncGunPackPartV2.STREAM_CODEC.encode(buffer, message);
                decoded = receiver.accept(ServerMessageSyncGunPackPartV2.STREAM_CODEC.decode(buffer).part());
            }
            equal(longJson, GunPackSyncCodec.decode(decoded).get(DataType.GUN_DATA).get(id), "new long JSON");

            Map<Identifier, String> many = new LinkedHashMap<>();
            for (int i = 0; i < 55; i++) many.put(Identifier.parse("fixture:item_" + i), "{\"fixture\":\"" + "x".repeat(20_000) + "\"}");
            var large = GunPackSyncSnapshot.prepare(Map.of(DataType.GUN_DATA, many));
            yes(large.legacyV1() == null, "legacy packet-size bound");
            // A cache only a v2 peer can read must still be preparable: the same snapshot serves
            // both peers. What must not happen is a v1 fallback for it.
            var modern = GunPackSyncSnapshot.prepare(Map.of(DataType.GUN_DATA,
                    Map.of(id, "{builtin_attachments:{scope:['fixture:scope']}}")));
            yes(modern.v1Parts().isEmpty(), "array-form builtins have no v1 chunks");
            yes(modern.legacyV1() == null, "array-form builtins have no legacy payload");
            yes(modern.v1Rejection() != null, "array-form builtins reject a v1 peer with a reason");
            yes(!modern.v2Parts().isEmpty(), "array-form builtins still reach a v2 peer");
        } finally {
            buffer.release();
        }
        // Extended data must travel only on the v2 channel, round-tripped by its own codec.
        var extended = Map.of(
                DataType.GUN_DATA, Map.of(id, "{\"builtin_attachments\":{\"scope\":\"fixture:scope\"}}"),
                DataType.ATTACHMENT_VARIANT_INDEX, Map.of(Identifier.parse("fixture:variant"),
                        "{\"display\":\"fixture:variant_display\",\"data\":\"fixture:variant_data\"}"),
                DataType.SLOT_ADAPTER_INDEX, Map.of(Identifier.parse("fixture:adapter"),
                        "{\"display\":\"fixture:adapter_display\",\"data\":\"fixture:adapter_data\"}"));
        var extendedSnapshot = GunPackSyncSnapshot.prepare(extended);
        yes(extendedSnapshot.legacyV1() == null, "extended cache has no legacy payload");
        yes(extendedSnapshot.v1Rejection() != null, "extended cache refuses the v1 gate");
        yes(extendedSnapshot.v1Parts().isEmpty(), "extended cache has no v1 chunks");
        var v2Receiver = new GunPackSync.Receiver();
        byte[] v2Decoded = null;
        // The buffer above was released when the first block ended; use a fresh one here.
        var extendedBuffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            for (var message : extendedSnapshot.v2Parts()) {
                extendedBuffer.clear();
                ServerMessageSyncGunPackPartV2.STREAM_CODEC.encode(extendedBuffer, message);
                v2Decoded = v2Receiver.accept(ServerMessageSyncGunPackPartV2.STREAM_CODEC.decode(extendedBuffer).part());
            }
        } finally {
            extendedBuffer.release();
        }
        equal(extended, GunPackSyncCodec.decode(v2Decoded), "v2 channel carries variants and adapters");

        // A plain cache still offers v1 to old peers; it must not be marked as rejected.
        yes(snapshot.v1Rejection() == null, "plain cache keeps the v1 gate open");
        yes(!snapshot.v1Parts().isEmpty(), "plain cache has v1 chunks");

        System.out.println("NeoForge gun-pack payload wire codec tests passed");
    }
    private static void yes(boolean value, String message) { if (!value) throw new AssertionError(message); }
    private static void equal(Object expected, Object actual, String message) {
        if (!java.util.Objects.equals(expected, actual)) throw new AssertionError(message + ": expected " + expected + ", got " + actual);
    }
}
