package com.tacz.guns.network.message;

import com.tacz.guns.GunMod;
import com.tacz.guns.config.sync.SyncConfig;
import com.tacz.guns.network.ClientPacketBridge;
import com.tacz.guns.network.NetworkHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.Nullable;

/** One impact notification drives the existing decal/surface/sound provider exactly once.
 * Unlike vanilla's particle broadcast, the configurable range keeps the shooter as an exception.
 * NeoForge 端口：Fabric ClientPlayNetworking/ServerPlayNetworking 改为可选(1.2.0)载荷 + connection.hasChannel 探测。 */
public record ServerMessageBulletHitBlock(Vec3 hit, Direction face, BlockPos block,
        String ammo, String gun, String display) implements CustomPacketPayload {
    public static final Type<ServerMessageBulletHitBlock> TYPE = new Type<>(Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "server_message_bullet_hit_block"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ServerMessageBulletHitBlock> STREAM_CODEC = StreamCodec.of(
            (buf, p) -> { buf.writeDouble(p.hit.x); buf.writeDouble(p.hit.y); buf.writeDouble(p.hit.z);
                buf.writeEnum(p.face); buf.writeBlockPos(p.block); buf.writeUtf(p.ammo); buf.writeUtf(p.gun); buf.writeUtf(p.display); },
            buf -> new ServerMessageBulletHitBlock(new Vec3(buf.readDouble(),buf.readDouble(),buf.readDouble()),
                    buf.readEnum(Direction.class),buf.readBlockPos(),buf.readUtf(),buf.readUtf(),buf.readUtf()));

    /** A separately negotiated channel encodes the one extra bit by its type. Old peers keep the legacy payload. */
    public record Incendiary(ServerMessageBulletHitBlock hit) implements CustomPacketPayload {
        public static final Type<Incendiary> TYPE = new Type<>(Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "incendiary_hit_block"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Incendiary> CODEC = STREAM_CODEC.map(Incendiary::new, Incendiary::hit);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }

    public static boolean shouldSend(int range, boolean shooter, double squaredDistance) {
        return shooter || range <= 0 || squaredDistance <= (double)range * range;
    }
    public void broadcast(ServerLevel level, @Nullable Entity shooter) {
        broadcast(level, shooter, false);
    }
    public void broadcast(ServerLevel level, @Nullable Entity shooter, boolean incendiary) {
        int range = SyncConfig.BULLET_HIT_BLOCK_EFFECT_SEND_DISTANCE.get();
        for (ServerPlayer player : level.players()) {
            if (!shouldSend(range, player == shooter, player.distanceToSqr(hit))) continue;
            if (incendiary && player.connection.hasChannel(Incendiary.TYPE))
                NetworkHandler.sendToClientPlayer(new Incendiary(this), player);
            else if (player.connection.hasChannel(TYPE))
                NetworkHandler.sendToClientPlayer(this, player);
        }
    }
    public static void handle(ServerMessageBulletHitBlock packet, IPayloadContext context) {
        handle(packet, context, false);
    }
    public static void handle(ServerMessageBulletHitBlock packet, IPayloadContext context, boolean incendiary) {
        context.enqueueWork(() -> ClientPacketBridge.invoke("onBulletHitBlock",
                new Class[]{ServerMessageBulletHitBlock.class, boolean.class}, packet, incendiary));
    }
}