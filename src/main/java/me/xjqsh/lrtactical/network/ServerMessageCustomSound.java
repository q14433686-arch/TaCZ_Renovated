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

/**
 * 上游 {@code SCustomSound} 的移植：服务端通知附近客户端「播放某个 display 里声明的音效键」。
 *
 * <p>音效 id 写在 display（资源包）里，服务端没有这份数据，只知道物品 id 与键名
 * （{@code death} / {@code release} / {@code attack_left} / {@code crit} …）。
 * 所以由服务端发「哪个 display + 哪个键 + 在哪」，客户端查自己的 display 再本地播放。
 */
public record ServerMessageCustomSound(Kind kind, Identifier displayId, String key, Vec3 pos,
                                       float volume, float pitch) implements CustomPacketPayload {
    public static final Identifier PACKET_ID = Identifier.fromNamespaceAndPath(EquipmentMod.MOD_ID, "s2c_custom_sound");
    public static final CustomPacketPayload.Type<ServerMessageCustomSound> TYPE = new CustomPacketPayload.Type<>(PACKET_ID);
    public static final StreamCodec<FriendlyByteBuf, ServerMessageCustomSound> CODEC =
            StreamCodec.ofMember(ServerMessageCustomSound::write, ServerMessageCustomSound::new);

    /** 上游的广播半径（格）。 */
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

    public static void handle(ServerMessageCustomSound message, IPayloadContext context) {
        context.enqueueWork(() -> LrClientBridge.invoke("onCustomSound",
                new Class[]{ServerMessageCustomSound.class}, message));
    }

    /** 发给 {@link #RANGE} 内的所有玩家；{@code except} 非空时跳过他（他本地已经播过）。 */
    public static void sendNearby(Level level, Vec3 pos, ServerMessageCustomSound message, @Nullable ServerPlayer except) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }
        double rangeSqr = RANGE * RANGE;
        for (ServerPlayer player : serverLevel.players()) {
            if (player != except && player.distanceToSqr(pos) <= rangeSqr) {
                com.tacz.guns.network.NetworkHandler.sendToClientPlayer(message, player);
            }
        }
    }
}