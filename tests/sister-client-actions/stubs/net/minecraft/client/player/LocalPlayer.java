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
    // 26.2：消息走继承自 Player 的 sendSystemMessage；这里不能再自己声明一份
    // messages（同名域会把父类的 record 藏起来，断言 parent.messages 就永远为空）。
    @Override public void sendSystemMessage(net.minecraft.network.chat.Component message) { super.sendSystemMessage(message); }
    @Override public void sendSystemMessage(net.minecraft.network.chat.Component message, boolean overlay) { super.sendSystemMessage(message, overlay); }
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
