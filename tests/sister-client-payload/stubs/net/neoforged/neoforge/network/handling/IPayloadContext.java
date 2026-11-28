package net.neoforged.neoforge.network.handling;
import java.util.concurrent.CompletableFuture;
import net.neoforged.neoforge.common.extensions.ICommonPacketListener;
public interface IPayloadContext {
 ICommonPacketListener listener();
 CompletableFuture<Void> enqueueWork(Runnable work);
}
