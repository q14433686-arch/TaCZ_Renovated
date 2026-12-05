package com.tacz.guns.network.message;

import com.tacz.guns.resource.network.*;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class Neo262PackCompatibilityTest {
    private static final Identifier ID = Identifier.parse("fixture:part");
    @Test void establishedChannelNamesAreNotReusedForOrdinalBodies() {
        assertEquals("tacz:server_sync_gun_pack_part_v1", ServerMessageSyncGunPackPart.Neo262V1.TYPE.id().toString());
        assertEquals("tacz:server_sync_gun_pack_part_v2", ServerMessageSyncGunPackPartV2.TYPE.id().toString());
        assertNotEquals(ServerMessageSyncGunPackPart.TYPE, ServerMessageSyncGunPackPart.Neo262V1.TYPE);
    }
    @Test void nameCodecPreservesUnicodeAndExtendedTypes() throws Exception {
        var cache = Map.of(DataType.SLOT_ADAPTER_DATA, Map.of(ID, "{\"name\":\"配件🔭\"}"));
        assertEquals(cache, GunPackSyncCodec.decode(GunPackSyncCodec.encode(cache)));
        assertFalse(GunPackSyncSchema.supportsV1(cache));
        assertTrue(GunPackSyncSchema.supportsV2(cache));
    }
    @Test void v1RejectsObjectBuiltinsEvenWithEscapedKeys() {
        var cache = Map.of(DataType.GUN_DATA, Map.of(ID, "{\"builtin_attachments\":{\"scope\":[\"fixture:a\"]}}"));
        assertFalse(GunPackSyncSchema.supportsV1(cache));
        assertTrue(GunPackSyncSchema.supportsV2(cache));
    }
    @Test void escapedOemKeyCannotBypassSenderSchemaNegotiation() {
        // Construct the backslash at runtime: Java resolves Unicode escapes before lexing.
        String key = "builtin_" + (char) 92 + "u0061ttachments";
        var cache = Map.of(DataType.GUN_DATA, Map.of(ID, "{\"" + key + "\":{\"scope\":[\"fixture:a\"]}}"));
        assertTrue(ServerMessageSyncGunPackPart.prepare(cache).extended());
        assertNull(ServerMessageSyncGunPackPart.prepare(cache).legacy());
    }
    @Test void eachOriginalChannelKeepsItsNameBasedBody() throws Exception {
        var cache = Map.of(DataType.GUN_DATA, Map.of(ID, "{}"));
        var snapshot = ServerMessageSyncGunPackPart.prepare(cache);
        var receiver = new GunPackSync.Receiver();
        byte[] complete = null;
        for (var part : snapshot.neo262Parts()) {
            var wire = new FriendlyByteBuf(Unpooled.buffer());
            try {
                ServerMessageSyncGunPackPartV2.STREAM_CODEC.encode(wire, new ServerMessageSyncGunPackPartV2(part));
                var decoded = ServerMessageSyncGunPackPartV2.STREAM_CODEC.decode(wire);
                complete = receiver.accept(decoded.part());
            } finally { wire.release(); }
        }
        assertNotNull(complete);
        assertEquals(cache, GunPackSyncCodec.decode(complete));
    }
    @Test void nameCodecRejectsTrailingDataAndMalformedUtf16() throws Exception {
        var bytes = GunPackSyncCodec.encode(Map.of(DataType.GUN_DATA, Map.of(ID, "{}")));
        assertThrows(java.io.IOException.class, () -> GunPackSyncCodec.decode(java.util.Arrays.copyOf(bytes, bytes.length + 1)));
        assertThrows(java.io.IOException.class, () -> GunPackSyncCodec.encode(Map.of(DataType.GUN_DATA, Map.of(ID, "\ud800"))));
    }
}
