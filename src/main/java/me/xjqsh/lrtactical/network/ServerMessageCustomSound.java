package me.xjqsh.lrtactical.network;

import me.xjqsh.lrtactical.EquipmentMod;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.Nullable;

/** Server instructs clients to look up a named sound in their local LR display. */
public record ServerMessageCustomSound(Kind kind, Identifier displayId, String key, Vec3 pos,
                                       float volume, float pitch) implements CustomPacketPayload {
    public static final Identifier PACKET_ID = Identifier.fromNamespaceAndPath(EquipmentMod.MOD_ID, "s2c_custom_sound");
    public static final Type<ServerMessageCustomSound> TYPE = new Type<>(PACKET_ID);
    public static final StreamCodec<FriendlyByteBuf, ServerMessageCustomSound> CODEC =
            StreamCodec.ofMember(ServerMessageCustomSound::write, ServerMessageCustomSound::new);
    public static final double RANGE = 64.0;

    public enum Kind { MELEE, THROWABLE }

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
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Send only within this dimension and range; exclude the locally predicting attacker when supplied. */
    public static void sendNearby(Level level, Vec3 pos, ServerMessageCustomSound message, @Nullable ServerPlayer except) {
        if (level instanceof ServerLevel serverLevel) {
            PacketDistributor.sendToPlayersNear(serverLevel, except, pos.x, pos.y, pos.z, RANGE, message);
        }
    }

    public static void handle(ServerMessageCustomSound message, IPayloadContext context) {
        Connection source = context.connection();
        context.enqueueWork(() -> LrClientBridge.invoke("onCustomSound",
                new Class[]{ServerMessageCustomSound.class, Connection.class}, message, source));
    }
}
