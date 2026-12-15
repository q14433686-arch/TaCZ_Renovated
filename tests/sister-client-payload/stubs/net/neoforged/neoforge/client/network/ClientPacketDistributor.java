package net.neoforged.neoforge.client.network;
import java.util.*;
public class ClientPacketDistributor {
 public static final List<Object> SENT = new ArrayList<>();
 public static void sendToServer(Object payload) { SENT.add(payload); }
}
