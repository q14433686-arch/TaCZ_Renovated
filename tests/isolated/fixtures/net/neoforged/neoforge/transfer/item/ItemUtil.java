package net.neoforged.neoforge.transfer.item;
import net.neoforged.neoforge.transfer.ResourceHandler; import net.minecraft.world.item.ItemStack;
public class ItemUtil {public static ItemStack getStack(ResourceHandler<ItemResource> h,int i){return h.getResource(i).toStack(h.getAmountAsInt(i));}}
