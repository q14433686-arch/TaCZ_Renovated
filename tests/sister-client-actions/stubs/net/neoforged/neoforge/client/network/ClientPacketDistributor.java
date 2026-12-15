package net.neoforged.neoforge.client.network;
import java.util.ArrayList;
import java.util.List;
public class ClientPacketDistributor {
    public static final List<Object> SENT = new ArrayList<>();
    public static void sendToServer(Object message) { SENT.add(message); }
}
