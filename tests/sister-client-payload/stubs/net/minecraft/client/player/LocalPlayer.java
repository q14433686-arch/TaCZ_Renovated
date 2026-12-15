package net.minecraft.client.player;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
public class LocalPlayer extends LivingEntity {
 public ClientPacketListener connection;
 public LocalPlayer(ClientPacketListener listener) { connection = listener; }
 public boolean isCreative() { return false; }
 public ItemStack getMainHandItem() { return new ItemStack(); }
}
