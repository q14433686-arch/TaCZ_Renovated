package net.minecraft.world.item;

import java.util.Objects;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

/** Small stack model. It does not implement enchantments or game durability. */
public class ItemStack {
    public static final ItemStack EMPTY = new ItemStack(null, "");
    private final Object item;
    public final String id;
    public int enchantmentLevel;
    public int appliedDurability;
    public int breakAt = Integer.MAX_VALUE;
    public boolean broken;
    public ItemStack(Object item, String id) { this.item = item; this.id = id; }
    public Object getItem() { return broken ? null : item; }
    public boolean isEmpty() { return item == null || broken; }
    public Object getAttackAnimation() { return "swing"; }
    public ItemStack copy() {
        var copy = new ItemStack(item, id);
        copy.enchantmentLevel = enchantmentLevel;
        copy.appliedDurability = appliedDurability;
        copy.breakAt = breakAt;
        copy.broken = broken;
        return copy;
    }
    public void hurtAndBreak(int amount, ServerLevel level, LivingEntity owner, Consumer<ItemStack> onBreak) {
        appliedDurability += amount;
        if (!broken && appliedDurability >= breakAt) {
            var brokenCopy = copy();
            broken = true;
            onBreak.accept(brokenCopy);
        }
    }
    public static boolean matches(ItemStack a, ItemStack b) {
        return a.item == b.item && Objects.equals(a.id, b.id);
    }
}
