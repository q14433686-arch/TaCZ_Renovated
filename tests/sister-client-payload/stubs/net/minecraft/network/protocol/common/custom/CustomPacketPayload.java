package net.minecraft.network.protocol.common.custom;
import net.minecraft.resources.Identifier;
public interface CustomPacketPayload {
 record Type<T extends CustomPacketPayload>(Identifier id) { }
 Type<? extends CustomPacketPayload> type();
}
