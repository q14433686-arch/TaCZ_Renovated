package net.neoforged.neoforge.items;
import net.minecraft.world.entity.player.Player; import net.minecraft.world.item.ItemStack;
public class ItemHandlerHelper { public static int given;
 public static void giveItemToPlayer(Player player,ItemStack stack){given+=stack.getCount();} }
