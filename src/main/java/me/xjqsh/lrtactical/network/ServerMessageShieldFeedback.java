package me.xjqsh.lrtactical.network;

import me.xjqsh.lrtactical.EquipmentMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 上游 {@code SShieldShake} + {@code SShieldDisable} 合并成一个包：通知持盾者本人播放受击动画。
 *
 * <ul>
 *   <li>{@link Kind#BLOCKED}：挡下一次伤害 → Lua 输入 {@code normal_shake}（叠加的 hit_by_bullet）；</li>
 *   <li>{@link Kind#DISABLED}：被斧头破防 → Lua 输入 {@code hard_shake}（hit_by_knife）。
 *       {@code shield_disabled} 冷却本身由 {@code ServerMessageCustomCooldown} 同步，这里不重复记。</li>
 * </ul>
 */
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