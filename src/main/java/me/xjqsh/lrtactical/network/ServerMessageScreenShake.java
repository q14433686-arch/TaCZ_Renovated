package me.xjqsh.lrtactical.network;

import me.xjqsh.lrtactical.EquipmentMod;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Explosion screen-shake parameters for nearby clients. */
public record ServerMessageScreenShake(double time, double radius, double amplitude, Vec3 position)
        implements CustomPacketPayload {
    public static final Identifier PACKET_ID = Identifier.fromNamespaceAndPath(EquipmentMod.MOD_ID, "s2c_screen_shake");
    public static final Type<ServerMessageScreenShake> TYPE = new Type<>(PACKET_ID);
    public static final StreamCodec<FriendlyByteBuf, ServerMessageScreenShake> CODEC =
            StreamCodec.ofMember(ServerMessageScreenShake::write, ServerMessageScreenShake::new);

    public ServerMessageScreenShake(FriendlyByteBuf buf) {
        this(buf.readDouble(), buf.readDouble(), buf.readDouble(),
                new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()));
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeDouble(time);
        buf.writeDouble(radius);
        buf.writeDouble(amplitude);
        buf.writeDouble(position.x);
        buf.writeDouble(position.y);
        buf.writeDouble(position.z);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ServerMessageScreenShake message, IPayloadContext context) {
        Connection source = context.connection();
        context.enqueueWork(() -> LrClientBridge.invoke("onScreenShake",
                new Class[]{ServerMessageScreenShake.class, Connection.class}, message, source));
    }
}
