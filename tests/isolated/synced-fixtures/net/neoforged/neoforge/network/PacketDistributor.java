package net.neoforged.neoforge.network;
import com.tacz.guns.network.message.ServerMessageUpdateEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import java.util.ArrayList;
import java.util.List;
public class PacketDistributor {
    public record Sent(String mode, Entity target, ServerMessageUpdateEntityData payload) {}
    public static final List<Sent> sent = new ArrayList<>();
    public static void sendToPlayer(ServerPlayer player, ServerMessageUpdateEntityData payload) {
        sent.add(new Sent("self", player, payload));
    }
    public static void sendToPlayersTrackingEntity(Entity entity, ServerMessageUpdateEntityData payload) {
        sent.add(new Sent("tracking", entity, payload));
    }
}
