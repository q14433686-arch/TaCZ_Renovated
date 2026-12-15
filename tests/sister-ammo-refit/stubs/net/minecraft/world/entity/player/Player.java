package net.minecraft.world.entity.player;
import net.minecraft.world.entity.LivingEntity; import net.minecraft.world.item.ItemStack;
public class Player extends LivingEntity {
 public final Inventory inventory=new Inventory(); public final Menu inventoryMenu=new Menu(); public boolean creative; public int dropped;
 public final java.util.List<String> messages=new java.util.ArrayList<>();
 public Inventory getInventory(){return inventory;} public boolean isCreative(){return creative;}
 public ItemStack getMainHandItem(){return inventory.getItem(inventory.selected);}
 public void displayClientMessage(net.minecraft.network.chat.Component message,boolean overlay){messages.add(message.value());}
 public void drop(ItemStack stack,boolean random){dropped+=stack.getCount();}
 public static class Menu { public int broadcasts; public void broadcastChanges(){broadcasts++;} }
}
