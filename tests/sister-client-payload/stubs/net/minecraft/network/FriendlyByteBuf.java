package net.minecraft.network;
import java.util.UUID;
public class FriendlyByteBuf {
 public UUID readUUID() { throw new UnsupportedOperationException(); }
 public int readVarInt() { throw new UnsupportedOperationException(); }
 public byte[] readByteArray(int max) { throw new UnsupportedOperationException(); }
 public void writeUUID(UUID value) { }
 public void writeVarInt(int value) { }
 public void writeByteArray(byte[] value) { }
}
