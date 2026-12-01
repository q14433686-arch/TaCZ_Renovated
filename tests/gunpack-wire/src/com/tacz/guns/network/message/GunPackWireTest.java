package com.tacz.guns.network.message;

import com.tacz.guns.resource.network.DataType;
import com.tacz.guns.resource.network.GunPackSync;
import com.tacz.guns.resource.network.GunPackSyncCodec;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/** Real Minecraft/Netty payload codecs, without loading a client or server. */
public final class GunPackWireTest {
    public static void main(String[] args) throws Exception {
        Identifier id = Identifier.parse("fixture:gun");
        var small = Map.of(DataType.GUN_DATA, Map.of(id, "{\"builtin_attachments\":{\"scope\":\"fixture:scope\"}}"));
        var snapshot = GunPackSyncSnapshot.prepare(small);
        yes(snapshot.legacy() != null, "small cache supports legacy");
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            // The legacy channel uses NBT-encoded DataType names, not Fabric ordinals.
            ServerMessageSyncGunPack.STREAM_CODEC.encode(buffer, snapshot.legacy());
            equal(small, ServerMessageSyncGunPack.STREAM_CODEC.decode(buffer).getCache(), "legacy wire round trip");
            var receiver = new GunPackSync.Receiver();
            byte[] decoded = null;
            for (var message : snapshot.parts()) {
                buffer.clear();
                ServerMessageSyncGunPackPart.STREAM_CODEC.encode(buffer, message);
                var part = ServerMessageSyncGunPackPart.STREAM_CODEC.decode(buffer).part();
                decoded = receiver.accept(part);
            }
            equal(small, GunPackSyncCodec.decode(decoded), "new packet codecs and inner snapshot");

            String longJson = "{\"fixture\":\"" + "x".repeat(32768) + "\"}";
            var longEntry = GunPackSyncSnapshot.prepare(Map.of(DataType.GUN_DATA, Map.of(id, longJson)));
            yes(longEntry.legacy() == null, "legacy 32767-character bound");
            receiver.clear();
            for (var message : longEntry.parts()) {
                buffer.clear();
                ServerMessageSyncGunPackPart.STREAM_CODEC.encode(buffer, message);
                decoded = receiver.accept(ServerMessageSyncGunPackPart.STREAM_CODEC.decode(buffer).part());
            }
            equal(longJson, GunPackSyncCodec.decode(decoded).get(DataType.GUN_DATA).get(id), "new long JSON");

            Map<Identifier, String> many = new LinkedHashMap<>();
            for (int i = 0; i < 55; i++) many.put(Identifier.parse("fixture:item_" + i), "{\"fixture\":\"" + "x".repeat(20_000) + "\"}");
            var large = GunPackSyncSnapshot.prepare(Map.of(DataType.GUN_DATA, many));
            yes(large.legacy() == null, "legacy packet-size bound");
            try {
                GunPackSyncSnapshot.prepare(Map.of(DataType.GUN_DATA,
                        Map.of(id, "{builtin_attachments:{scope:['fixture:scope']}}")));
                throw new AssertionError("new schema should not be sent to v1 clients");
            } catch (IOException expected) { }
        } finally {
            buffer.release();
        }
        System.out.println("NeoForge gun-pack payload wire codec tests passed");
    }
    private static void yes(boolean value, String message) { if (!value) throw new AssertionError(message); }
    private static void equal(Object expected, Object actual, String message) {
        if (!java.util.Objects.equals(expected, actual)) throw new AssertionError(message + ": expected " + expected + ", got " + actual);
    }
}
