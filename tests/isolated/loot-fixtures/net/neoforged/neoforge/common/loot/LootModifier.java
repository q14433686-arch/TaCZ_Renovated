package net.neoforged.neoforge.common.loot;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
public abstract class LootModifier implements IGlobalLootModifier {
    private final LootItemCondition[] condition;
    private final int priority;
    protected LootModifier(LootItemCondition[] condition, int priority) { this.condition = condition; this.priority = priority; }
    protected static <T extends LootModifier> RecordCodecBuilder.Group<T> codecStart(RecordCodecBuilder.Instance<T> instance) { return new RecordCodecBuilder.Group<>(); }
    public int priority() { return priority; }
    public final ObjectArrayList<ItemStack> apply(ObjectArrayList<ItemStack> generated, LootContext context) {
        if (condition != null) {
            for (LootItemCondition c : condition) if (c != null && !c.test(context)) return generated;
        }
        return doApply(generated, context);
    }
    protected abstract ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generated, LootContext context);
}
