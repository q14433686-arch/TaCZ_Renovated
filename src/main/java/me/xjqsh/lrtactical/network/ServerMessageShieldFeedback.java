package me.xjqsh.lrtactical.network;

import me.xjqsh.lrtactical.EquipmentMod;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Cosmetic blocked/disabled feedback for the shield holder. */
public record ServerMessageShieldFeedback(Kind kind) implements CustomPacketPayload {
    public static final Identifier PACKET_ID = Identifier.fromNamespaceAndPath(EquipmentMod.MOD_ID, "s2c_shield_feedback");
    public static final Type<ServerMessageShieldFeedback> TYPE = new Type<>(PACKET_ID);
    public static final StreamCodec<FriendlyByteBuf, ServerMessageShieldFeedback> CODEC =
            StreamCodec.ofMember(ServerMessageShieldFeedback::write, ServerMessageShieldFeedback::new);

    public enum Kind {
        BLOCKED("normal_shake"), DISABLED("hard_shake");
        private final String trigger;
        Kind(String trigger) { this.trigger = trigger; }
        public String getTrigger() { return trigger; }
    }

    public ServerMessageShieldFeedback(FriendlyByteBuf buf) {
        this(buf.readEnum(Kind.class));
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeEnum(kind);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ServerMessageShieldFeedback message, IPayloadContext context) {
        Connection source = context.connection();
        context.enqueueWork(() -> LrClientBridge.invoke("onShieldFeedback",
                new Class[]{ServerMessageShieldFeedback.class, Connection.class}, message, source));
    }
}
