package net.neoforged.neoforge.common.loot;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import java.util.Optional;
public abstract class LootModifier implements IGlobalLootModifier {
    private final Optional<Holder<LootItemCondition>> condition;
    private final int priority;
    protected LootModifier(Optional<Holder<LootItemCondition>> condition, int priority) { this.condition = condition; this.priority = priority; }
    protected static <T extends LootModifier> RecordCodecBuilder.Group<T> codecStart(RecordCodecBuilder.Instance<T> instance) { return new RecordCodecBuilder.Group<>(); }
    public int priority() { return priority; }
    public final ObjectArrayList<ItemStack> apply(ObjectArrayList<ItemStack> generated, LootContext context) {
        return condition.isEmpty() || condition.get().value().test(context) ? doApply(generated, context) : generated;
    }
    protected abstract ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generated, LootContext context);
}
