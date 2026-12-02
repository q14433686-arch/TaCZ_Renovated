package com.tacz.guns.network.message;

import com.tacz.guns.GunMod;
import com.tacz.guns.network.NetworkHandler;
import com.tacz.guns.resource.network.DataType;
import com.tacz.guns.resource.network.GunPackSync;
import com.tacz.guns.resource.network.GunPackSyncCodec;
import com.tacz.guns.resource.network.GunPackSyncSchema;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * One immutable server snapshot can be sent to every player in a datapack-sync event.
 *
 * <p>The snapshot holds the full cache (including attachment variants and slot adapters) but
 * only encodes what a given peer can actually understand:</p>
 * <ul>
 *   <li>v2 channel advertised → full cache over the v2 chunked channel;</li>
 *   <li>only the v1 chunked channel → v1 subset; refused if that subset is not equivalent;</li>
 *   <li>only the legacy packet → the legacy map (fallback), under the same equivalence rule.</li>
 * </ul>
 *
 * <p>A pack that needs v2 is therefore never silently truncated for an old peer: if the peer
 * has no v2 channel and the v1 subset would behave differently, the player is disconnected
 * with an explanation instead of receiving data the server would interpret differently.</p>
 */
public final class GunPackSyncSnapshot {
    // Leave headroom below the vanilla 1 MiB payload cap for packet/channel framing.
    private static final int MAX_LEGACY_BYTES = 1024 * 1024 - 1024;
    private final List<ServerMessageSyncGunPackPartV2> v2Parts;
    private final List<ServerMessageSyncGunPackPart> v1Parts;
    private final @Nullable ServerMessageSyncGunPack legacy;
    private final @Nullable String v1Rejection;

    private GunPackSyncSnapshot(List<ServerMessageSyncGunPackPartV2> v2Parts,
                                List<ServerMessageSyncGunPackPart> v1Parts,
                                @Nullable ServerMessageSyncGunPack legacy,
                                @Nullable String v1Rejection) {
        this.v2Parts = v2Parts;
        this.v1Parts = v1Parts;
        this.legacy = legacy;
        this.v1Rejection = v1Rejection;
    }

    public static GunPackSyncSnapshot prepare(Map<DataType, Map<Identifier, String>> input) throws IOException {
        if (!GunPackSyncSchema.supportsV2(input)) {
            throw new IOException("Gun pack contains a data type this build cannot represent");
        }
        var cache = new EnumMap<DataType, Map<Identifier, String>>(DataType.class);
        input.forEach((type, entries) -> {
            if (GunPackSyncSchema.isV2Type(type)) cache.put(type, Map.copyOf(entries));
        });
        var snapshot = Map.copyOf(cache);

        var v1Cache = GunPackSyncSchema.v1Subset(snapshot);
        boolean v1Representable = GunPackSyncSchema.supportsV1(v1Cache);
        boolean extended = GunPackSyncSchema.hasExtendedData(snapshot);
        List<ServerMessageSyncGunPackPart> v1Parts = List.of();
        ServerMessageSyncGunPack legacy = null;
        String v1Rejection = null;
        if (!v1Representable) {
            // Extended OEM data cannot be expressed by a pre-1.2 client; do not offer v1 at all.
            v1Rejection = "This gun pack needs a TaCZ client with the negotiated attachment schema.";
        } else if (extended) {
            // Variants/adapters exist: a v1 peer would run different attachment rules, which is
            // worse than refusing the connection.
            v1Rejection = "This gun pack contains attachment variants or slot adapters that this client cannot represent.";
        } else {
            byte[] v1Raw = GunPackSyncCodec.encode(v1Cache);
            v1Parts = GunPackSync.compressAndSplit(v1Raw).stream().map(ServerMessageSyncGunPackPart::new).toList();
            legacy = new ServerMessageSyncGunPack(v1Cache);
            if (!fitsLegacyCodec(legacy)) legacy = null;
        }

        byte[] raw = GunPackSyncCodec.encode(snapshot);
        var chunks = GunPackSync.compressAndSplit(raw);
        var v2Parts = chunks.stream().map(ServerMessageSyncGunPackPartV2::new).toList();
        GunMod.LOGGER.info("Prepared gun-pack sync: {} bytes -> {} bytes in {} v2 part(s); v1_parts={} legacy_v1={}",
                raw.length, chunks.getFirst().compressedSize(), chunks.size(), v1Parts.size(), legacy != null);
        return new GunPackSyncSnapshot(v2Parts, v1Parts, legacy, v1Rejection);
    }

    private static boolean fitsLegacyCodec(ServerMessageSyncGunPack message) {
        var buffer = new FriendlyByteBuf(Unpooled.buffer(256, MAX_LEGACY_BYTES));
        try {
            // This is the real established NeoForge codec, including its NBT-encoded type names
            // and 32767-character JSON limit; Fabric's enum-ordinal size is not equivalent.
            ServerMessageSyncGunPack.STREAM_CODEC.encode(buffer, message);
            return true;
        } catch (RuntimeException notRepresentable) {
            return false;
        } finally {
            buffer.release();
        }
    }

    // Package-private access permits exercising both production wire codecs without a running server.
    List<ServerMessageSyncGunPackPartV2> v2Parts() { return v2Parts; }
    List<ServerMessageSyncGunPackPart> v1Parts() { return v1Parts; }
    @Nullable ServerMessageSyncGunPack legacyV1() { return legacy; }
    @Nullable String v1Rejection() { return v1Rejection; }

    public void send(ServerPlayer player) {
        if (player.connection.hasChannel(ServerMessageSyncGunPackPartV2.TYPE)) {
            for (var part : v2Parts) {
                NetworkHandler.sendToClientPlayer(part, player);
            }
            return;
        }
        if (v1Rejection != null) {
            player.connection.disconnect(Component.literal(v1Rejection));
            return;
        }
        if (player.connection.hasChannel(ServerMessageSyncGunPackPart.TYPE) && !v1Parts.isEmpty()) {
            for (var part : v1Parts) {
                NetworkHandler.sendToClientPlayer(part, player);
            }
            return;
        }
        if (legacy != null) {
            NetworkHandler.sendToClientPlayer(legacy, player);
            return;
        }
        player.connection.disconnect(Component.literal("This gun pack needs a TaCZ client with chunked pack synchronization."));
    }
}
