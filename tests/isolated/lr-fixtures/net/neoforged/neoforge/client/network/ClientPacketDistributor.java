package net.neoforged.neoforge.client.network;

import java.util.ArrayList;
import java.util.List;

/** Records what would have been sent, not an actual connection or network send. */
public final class ClientPacketDistributor {
    public static final List<Object> sent = new ArrayList<>();
    public static void sendToServer(Object message) { sent.add(message); }
}
