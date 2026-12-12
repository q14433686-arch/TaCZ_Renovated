package net.minecraft.world.level.storage.loot;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import java.util.List;
import java.util.function.Consumer;
public class LootTable {
    public final List<ItemStack> items;
    public boolean fail;
    public int rawCalls;
    public Identifier id = Identifier.parse("neoforge:unknown_loot_table");
    public LootTable(List<ItemStack> items) { this.items = items; }
    public Identifier getLootTableId() { return id; }
    public void getRandomItemsRaw(LootContext context, Consumer<ItemStack> output) {
        rawCalls++;
        for (ItemStack stack : items) output.accept(stack);
        if (fail) throw new IllegalStateException("synthetic failure");
    }
    public static Consumer<ItemStack> createStackSplitter(ServerLevel level, Consumer<ItemStack> output) {
        return stack -> {
            if (!stack.enabled()) return;
            for (int left = stack.count(); left > 0; ) {
                int size = Math.min(left, stack.maxStackSize());
                output.accept(stack.copyWithCount(size));
                left -= size;
            }
        };
    }
}
