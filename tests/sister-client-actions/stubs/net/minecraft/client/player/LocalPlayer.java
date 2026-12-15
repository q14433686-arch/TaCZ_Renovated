package net.minecraft.client.player;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.client.gameplay.LocalPlayerDataHolder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
public class LocalPlayer extends net.minecraft.world.entity.player.Player implements IClientPlayerGunOperator {
    public IGunOperator operator;
    public LocalPlayerDataHolder data;
    public boolean dead; public int unloadCalls, reloadCalls; public long shootCooldown;
    public final java.util.List<String> messages = new java.util.ArrayList<>();
    public void displayClientMessage(net.minecraft.network.chat.Component message, boolean overlay) { messages.add(message.key()); }
    @Override public void unloadAmmo() { unloadCalls++; new com.tacz.guns.client.gameplay.LocalPlayerUnload(data, this).unloadAmmo(); }
    @Override public void reload() { if (!data.isTimedStateLocked()) { reloadCalls++; data.autoReloadSuppressed=false; } }
    @Override public long getClientShootCoolDown() { return shootCooldown; }
    public ItemStack getMainHandItem() { return inventory.getItem(inventory.selected); }
    public Inventory getInventory() { return inventory; }
    public boolean isDeadOrDying() { return dead; }
    @Override public LocalPlayerDataHolder getDataHolder() { return data; }
    @Override public void bolt() { }
    @Override public void aim(boolean value) { new com.tacz.guns.client.gameplay.LocalPlayerAim(data, this).aim(value); }
}
