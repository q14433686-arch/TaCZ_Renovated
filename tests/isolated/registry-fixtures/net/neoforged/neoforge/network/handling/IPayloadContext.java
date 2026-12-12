package net.neoforged.neoforge.network.handling;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import java.util.concurrent.CompletableFuture;
public interface IPayloadContext {
    CompletableFuture<Void> enqueueWork(Runnable task);
    Connection connection();
    void reply(Object payload);
    default void disconnect(Component reason) { connection().disconnect(reason); }
}
