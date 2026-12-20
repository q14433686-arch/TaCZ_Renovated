package net.minecraft.world.item.enchantment;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
public final class EnchantmentHelper {
 public static int getItemEnchantmentLevel(Holder<Enchantment> enchantment,ItemStack stack){return stack.enchantmentLevel;}
}
