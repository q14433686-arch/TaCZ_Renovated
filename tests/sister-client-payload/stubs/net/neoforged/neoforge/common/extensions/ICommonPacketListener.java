package net.neoforged.neoforge.common.extensions;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
public interface ICommonPacketListener {
 Connection getConnection();
 void disconnect(Component reason);
}
