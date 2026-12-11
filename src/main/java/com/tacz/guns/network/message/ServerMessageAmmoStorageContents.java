package com.tacz.guns.network.message;

import com.tacz.guns.inventory.AmmoStorageEntry;
import com.tacz.guns.inventory.AmmoStorageMenu;
import com.tacz.guns.network.ClientPacketBridge;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

/**
 * Server -> client bulk contents for an open ammo storage menu.
 *
 * <p>NeoForge port: Fabric {@code ServerPlayNetworking.Context} becomes {@link IPayloadContext},
 * and the client-only handler is routed through {@link ClientPacketBridge} so this payload
 * class stays dedicated-server safe (house rule: no client types in a dual-side constant pool).
 */
public record ServerMessageAmmoStorageContents(int containerId, int capacityStacks, long usedStacks,
                                               List<AmmoStorageEntry> entries) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ServerMessageAmmoStorageContents> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath("tacz", "server_message_ammo_storage_contents"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ServerMessageAmmoStorageContents> STREAM_CODEC =
            StreamCodec.of((buf, message) -> encode(message, buf), ServerMessageAmmoStorageContents::decode);

    @Override
    public @NotNull CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public ServerMessageAmmoStorageContents {
        entries = List.copyOf(entries);
    }

    public static void encode(ServerMessageAmmoStorageContents message, RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(message.containerId);
        buf.writeVarInt(message.capacityStacks);
        buf.writeVarLong(message.usedStacks);
        buf.writeVarInt(message.entries.size());
        for (AmmoStorageEntry entry : message.entries) {
            buf.writeVarInt(entry.id());
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, entry.sample());
            buf.writeVarLong(entry.count());
            buf.writeVarLong(entry.remainingCapacity());
        }
    }

    public static ServerMessageAmmoStorageContents decode(RegistryFriendlyByteBuf buf) {
        int containerId = buf.readVarInt();
        int capacityStacks = buf.readVarInt();
        long usedStacks = buf.readVarLong();
        int size = buf.readVarInt();
        if (capacityStacks < 0 || usedStacks < 0 || size < 0 || size > AmmoStorageMenu.STORAGE_SLOT_COUNT) {
            throw new DecoderException("Invalid ammo storage entry count: " + size);
        }
        List<AmmoStorageEntry> entries = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            int id = buf.readVarInt();
            ItemStack sample = ItemStack.OPTIONAL_STREAM_CODEC.decode(buf);
            long count = buf.readVarLong();
            long remaining = buf.readVarLong();
            if (id < 0 || sample.isEmpty() || count <= 0 || remaining < 0) {
                throw new DecoderException("Invalid ammo storage entry");
            }
            entries.add(new AmmoStorageEntry(id, sample, count, remaining));
        }
        return new ServerMessageAmmoStorageContents(containerId, capacityStacks, usedStacks, entries);
    }

    public static void handle(ServerMessageAmmoStorageContents message, IPayloadContext context) {
        context.enqueueWork(() -> ClientPacketBridge.invoke(
                "onAmmoStorageContents", new Class[]{ServerMessageAmmoStorageContents.class}, message));
    }
}
