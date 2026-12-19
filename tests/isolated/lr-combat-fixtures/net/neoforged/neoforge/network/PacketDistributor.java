package net.neoforged.neoforge.network;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;

public final class PacketDistributor {
    public static final List<Object> sent = new ArrayList<>();
    public static void sendToPlayer(ServerPlayer player, Object message) { sent.add(message); }
}
