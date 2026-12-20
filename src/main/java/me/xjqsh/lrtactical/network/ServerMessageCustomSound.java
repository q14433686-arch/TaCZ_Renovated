package me.xjqsh.lrtactical.network;

import me.xjqsh.lrtactical.EquipmentMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.Nullable;

public record ServerMessageCustomSound(Kind kind, Identifier displayId, String key, Vec3 pos,
                                       float volume, float pitch) implements CustomPacketPayload {
    public static final Identifier PACKET_ID = Identifier.fromNamespaceAndPath(EquipmentMod.MOD_ID, "s2c_custom_sound");
    public static final CustomPacketPayload.Type<ServerMessageCustomSound> TYPE = new CustomPacketPayload.Type<>(PACKET_ID);
    public static final StreamCodec<FriendlyByteBuf, ServerMessageCustomSound> CODEC =
            StreamCodec.ofMember(ServerMessageCustomSound::write, ServerMessageCustomSound::new);
    public static final double RANGE = 64.0;

    public enum Kind {
        MELEE, THROWABLE
    }

    public ServerMessageCustomSound(FriendlyByteBuf buf) {
        this(buf.readEnum(Kind.class), buf.readIdentifier(), buf.readUtf(),
                new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()), buf.readFloat(), buf.readFloat());
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeEnum(kind);
        buf.writeIdentifier(displayId);
        buf.writeUtf(key);
        buf.writeDouble(pos.x);
        buf.writeDouble(pos.y);
        buf.writeDouble(pos.z);
        buf.writeFloat(volume);
        buf.writeFloat(pitch);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void sendNearby(Level level, Vec3 pos, ServerMessageCustomSound message, @Nullable ServerPlayer except) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        for (ServerPlayer player : serverLevel.players()) {
            if (player != except && player.distanceToSqr(pos) <= RANGE * RANGE) {
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, message);
            }
        }
    }

    public static void handle(ServerMessageCustomSound message, IPayloadContext context) {
        context.enqueueWork(() -> LrClientBridge.invoke("onCustomSound",
                new Class[]{ServerMessageCustomSound.class}, message));
    }
}
