package net.minecraft.client.player;
import com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.client.gameplay.LocalPlayerDataHolder;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
public class LocalPlayer implements IClientPlayerGunOperator {
    public final Inventory inventory = new Inventory();
    public IGunOperator operator;
    public LocalPlayerDataHolder data;
    public boolean dead;
    public ItemStack getMainHandItem() { return inventory.getItem(inventory.selected); }
    public Inventory getInventory() { return inventory; }
    public boolean isDeadOrDying() { return dead; }
    @Override public LocalPlayerDataHolder getDataHolder() { return data; }
    @Override public void bolt() { }
    @Override public void aim(boolean value) { new com.tacz.guns.client.gameplay.LocalPlayerAim(data, this).aim(value); }
}
