package me.xjqsh.lrtactical.network;

import me.xjqsh.lrtactical.EquipmentMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ServerMessageShieldFeedback(Kind kind) implements CustomPacketPayload {
    public static final Identifier PACKET_ID = Identifier.fromNamespaceAndPath(EquipmentMod.MOD_ID, "s2c_shield_feedback");
    public static final CustomPacketPayload.Type<ServerMessageShieldFeedback> TYPE = new CustomPacketPayload.Type<>(PACKET_ID);
    public static final StreamCodec<FriendlyByteBuf, ServerMessageShieldFeedback> CODEC =
            StreamCodec.ofMember(ServerMessageShieldFeedback::write, ServerMessageShieldFeedback::new);

    public enum Kind {
        BLOCKED("normal_shake"),
        DISABLED("hard_shake");

        private final String trigger;

        Kind(String trigger) {
            this.trigger = trigger;
        }

        public String getTrigger() {
            return trigger;
        }
    }

    public ServerMessageShieldFeedback(FriendlyByteBuf buf) {
        this(buf.readEnum(Kind.class));
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeEnum(kind);
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ServerMessageShieldFeedback message, IPayloadContext context) {
        context.enqueueWork(() -> LrClientBridge.invoke("onShieldFeedback",
                new Class[]{ServerMessageShieldFeedback.class}, message));
    }
}
