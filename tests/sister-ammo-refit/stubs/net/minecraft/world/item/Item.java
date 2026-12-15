package net.minecraft.world.item;
import java.util.Optional; import net.minecraft.network.chat.Component; import net.minecraft.world.inventory.tooltip.TooltipComponent;
public class Item {
 public static class Properties { }
 public Item() { } public Item(Properties properties) { }
 public Component getName(ItemStack stack) { return Component.translatable("fixture"); }
 public Optional<TooltipComponent> getTooltipImage(ItemStack stack) { return Optional.empty(); }
}
