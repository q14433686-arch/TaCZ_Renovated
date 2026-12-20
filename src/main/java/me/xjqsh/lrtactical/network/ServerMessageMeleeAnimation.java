package me.xjqsh.lrtactical.network;

import me.xjqsh.lrtactical.EquipmentMod;
import me.xjqsh.lrtactical.api.melee.MeleeAction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ServerMessageMeleeAnimation(int entityId, MeleeAction action, int combo) implements CustomPacketPayload {
    public static final Identifier PACKET_ID = Identifier.fromNamespaceAndPath(EquipmentMod.MOD_ID, "s2c_melee_animation");
    public static final CustomPacketPayload.Type<ServerMessageMeleeAnimation> TYPE = new CustomPacketPayload.Type<>(PACKET_ID);
    public static final StreamCodec<FriendlyByteBuf, ServerMessageMeleeAnimation> CODEC =
            StreamCodec.ofMember(ServerMessageMeleeAnimation::write, ServerMessageMeleeAnimation::new);

    public ServerMessageMeleeAnimation(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readEnum(MeleeAction.class), buf.readVarInt());
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeEnum(action);
        buf.writeVarInt(combo);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ServerMessageMeleeAnimation message, IPayloadContext context) {
        context.enqueueWork(() -> LrClientBridge.invoke("onMeleeAnimation",
                new Class[]{ServerMessageMeleeAnimation.class}, message));
    }
}
