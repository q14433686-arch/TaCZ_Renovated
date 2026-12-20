package com.tacz.guns.api.item.ammo;

import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAmmoBox;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.EmptyResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.item.VanillaContainerWrapper;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import javax.annotation.Nullable;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.concurrent.CopyOnWriteArrayList;

/** Selection of optional addon sources, with the normal player inventory as fallback. */
public final class AmmoSourceRegistry {
    /** Inventory#getContainerSize() of the vanilla player inventory (36 main + 4 armour + 1 offhand). */
    private static final int PLAYER_INVENTORY_SLOTS = 41;
    private static final CopyOnWriteArrayList<AmmoSourceProvider> PROVIDERS = new CopyOnWriteArrayList<>();
    private static final ThreadLocal<RefundScope> REFUND_SCOPE = new ThreadLocal<>();

    private record RefundScope(LivingEntity shooter, ItemStack gun, Optional<AmmoSource> source, RefundScope previous) { }

    private static final AmmoSource ENTITY_INVENTORY = new AmmoSource() {
        @Override
        public boolean hasAmmo(LivingEntity shooter, ItemStack gunItem) {
            return AmmoSourceRegistry.hasAmmo(handler(shooter), owner(shooter), gunItem);
        }

        @Override
        public int consumeAmmo(LivingEntity shooter, ItemStack gunItem, int requestedAmount) {
            return AmmoSourceRegistry.consumeAmmo(handler(shooter), owner(shooter), gunItem, requestedAmount);
        }
    };

    private AmmoSourceRegistry() {
    }

    /**
     * 显式 opt-in：能把弹药盒整格原子替换掉的处理器。
     *
     * <p>仅仅实现可写接口是不够的 —— 那个 setter 不是通用 API，可能拒绝一次
     * 意料之外的调用。{@link ResourceHandler} 的 {@code exchange} 只保证
     * 「同一资源、不改组件」的替换，而弹药盒的余量记在组件上，所以这里要一个
     * 能拿到「原样的一格 + 想换成的一格」的显式契约。</p>
     *
     * <p>传给这两个方法的快照都是脱离的副本。查询不得改动任何东西；替换必须
     * 在「当前格（连数量与组件）仍等于 {@code expected}」时原子地装上
     * {@code replacement}，装上了才返回 true。返回 false 时必须原样留下那一格。
     * 两个方法都在拥有该库存的线程上运行。</p>
     */
    public interface AmmoBoxSlotHandler extends ResourceHandler<ItemResource> {
        boolean canReplaceAmmoBox(int slot, ItemStack expected);

        boolean replaceAmmoBox(int slot, ItemStack expected, ItemStack replacement);
    }

    /** The player a handler is known to belong to, or null when the caller cannot say. */
    private static Player owner(LivingEntity shooter) {
        return shooter instanceof Player player ? player : null;
    }

    private static ResourceHandler<ItemResource> handler(LivingEntity shooter) {
        if (shooter instanceof Player player) {
            return VanillaContainerWrapper.of(player.getInventory());
        }
        return EmptyResourceHandler.instance();
    }

    /**
     * Register once during common initialization. Providers are process-lifetime callbacks;
     * they must not retain players or worlds. Registration is thread-safe and resolution
     * observes a stable snapshot in registration order.
     */
    public static void register(AmmoSourceProvider provider) {
        PROVIDERS.add(Objects.requireNonNull(provider, "provider"));
    }

    /** First registered provider accepting this entity/gun, without the inventory fallback. */
    public static Optional<AmmoSource> findCustomAmmoSource(LivingEntity shooter, ItemStack gunItem) {
        for (AmmoSourceProvider provider : PROVIDERS) {
            AmmoSource source = provider.findAmmoSource(shooter, gunItem);
            if (source != null) {
                return Optional.of(source);
            }
        }
        return Optional.empty();
    }

    public static AmmoSource getAmmoSource(LivingEntity shooter, ItemStack gunItem) {
        return findCustomAmmoSource(shooter, gunItem).orElse(ENTITY_INVENTORY);
    }

    /**
     * Run a synchronous gun mutation while retaining its original refund destination.
     * An attachment change can itself change which provider accepts the gun; ammunition
     * already loaded must not silently switch to the new destination. Nested scopes and
     * exceptions restore the previous selection. Other source queries remain live.
     */
    public static void withRefundSourceSnapshot(LivingEntity shooter, ItemStack gunItem, Runnable mutation) {
        Objects.requireNonNull(mutation, "mutation");
        Optional<AmmoSource> source = findCustomAmmoSource(shooter, gunItem);
        RefundScope previous = REFUND_SCOPE.get();
        REFUND_SCOPE.set(new RefundScope(shooter, gunItem, source, previous));
        try {
            mutation.run();
        } finally {
            if (previous == null) {
                REFUND_SCOPE.remove();
            } else {
                REFUND_SCOPE.set(previous);
            }
        }
    }

    /** Selected custom refund destination, or empty for the ordinary inventory. */
    public static Optional<AmmoSource> findCustomAmmoSourceForRefund(LivingEntity shooter, ItemStack gunItem) {
        for (RefundScope scope = REFUND_SCOPE.get(); scope != null; scope = scope.previous()) {
            if (scope.shooter() == shooter && scope.gun() == gunItem) {
                return scope.source();
            }
        }
        return findCustomAmmoSource(shooter, gunItem);
    }

    /** Clamp a custom source's response; the source itself is responsible for atomic mutation. */
    public static int returnAmmoToSource(AmmoSource source, LivingEntity shooter, ItemStack gunItem, int offered) {
        Objects.requireNonNull(source, "source");
        if (offered <= 0) {
            return 0;
        }
        return Math.max(0, Math.min(offered, source.returnAmmo(shooter, gunItem, offered)));
    }

    /** Empty means normal inventory; a present zero must never fall back to vanilla items. */
    public static OptionalInt returnToCustomSource(LivingEntity shooter, ItemStack gunItem, int offered) {
        Optional<AmmoSource> source = findCustomAmmoSourceForRefund(shooter, gunItem);
        return source.isEmpty() ? OptionalInt.empty()
                : OptionalInt.of(returnAmmoToSource(source.get(), shooter, gunItem, offered));
    }

    public static boolean hasAmmo(LivingEntity shooter, ItemStack gunItem) {
        return getAmmoSource(shooter, gunItem).hasAmmo(shooter, gunItem);
    }

    public static int consumeAmmo(LivingEntity shooter, ItemStack gunItem, int requestedAmount) {
        if (requestedAmount <= 0) {
            return 0;
        }
        int consumed = getAmmoSource(shooter, gunItem).consumeAmmo(shooter, gunItem, requestedAmount);
        return Math.max(0, Math.min(consumed, requestedAmount));
    }

    /**
     * Checks usable sources without mutating them. Finite ammo boxes need the standard
     * player-inventory wrapper or an {@link AmmoBoxSlotHandler}; other handlers can still
     * supply extractable loose ammo or creative boxes.
     *
     * <p>26.2 的 {@code VanillaContainerWrapper} 无法反查它包装的容器，所以「原版玩家背包」
     * 这条隐式路径必须由调用方把 owner 一起传进来；ownerless 重载只认
     * {@link AmmoBoxSlotHandler}。</p>
     */
    public static boolean hasAmmo(ResourceHandler<ItemResource> itemHandler, ItemStack gunItem) {
        return hasAmmo(itemHandler, null, gunItem);
    }

    @SuppressWarnings("deprecation") // We have no transaction parameter; NeoForge explicitly permits this bridge.
    public static boolean hasAmmo(ResourceHandler<ItemResource> itemHandler, @Nullable Player owner, ItemStack gunItem) {
        for (int i = 0; i < itemHandler.size(); i++) {
            ItemStack ammoStack = ItemUtil.getStack(itemHandler, i);
            if (ammoStack.isEmpty()) {
                continue;
            }
            if (ammoStack.getItem() instanceof IAmmo ammo && ammo.isAmmoOfGun(gunItem, ammoStack)) {
                // A simulation must always be aborted, even on success or an exception.
                // Nest under an existing transaction because a provider may query reentrantly;
                // otherwise open a root. Never commit this read-only probe.
                int extractable;
                try (Transaction probe = Transaction.open(Transaction.getCurrentOpenedTransaction())) {
                    extractable = itemHandler.extract(i, itemHandler.getResource(i), 1, probe);
                }
                if (extractable > 0) {
                    return true;
                }
            }
            if (ammoStack.getItem() instanceof IAmmoBox ammoBox && ammoBox.isAmmoBoxOfGun(gunItem, ammoStack)
                    && (ammoBox.isCreative(ammoStack) || ammoBox.isAllTypeCreative(ammoStack)
                    || ammoBox.getAmmoCount(ammoStack) > 0 && canReplaceBox(itemHandler, owner, i, ammoStack))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Consumes up to {@code requestedAmount} rounds across loose ammo and finite boxes.
     *
     * <p>All extractions and box replacements run inside one root transfer transaction:
     * any failure aborts the whole call, so the shooter never pays for a partial result.
     * A finite box is never mutated in place — the handler-owned stack is replaced
     * through {@link AmmoBoxSlotHandler} (or the vanilla player inventory) only after the
     * new stack has been built from a detached copy.</p>
     */
    public static int consumeAmmo(ResourceHandler<ItemResource> itemHandler, ItemStack gunItem, int requestedAmount) {
        return consumeAmmo(itemHandler, null, gunItem, requestedAmount);
    }

    public static int consumeAmmo(ResourceHandler<ItemResource> itemHandler, @Nullable Player owner, ItemStack gunItem, int requestedAmount) {
        if (requestedAmount <= 0) {
            return 0;
        }

        int remaining = requestedAmount;
        try (Transaction transaction = Transaction.openRoot()) {
            for (int i = 0; i < itemHandler.size() && remaining > 0; i++) {
                ItemResource resource = itemHandler.getResource(i);
                if (resource.isEmpty()) {
                    continue;
                }

                ItemStack ammoStack = ItemUtil.getStack(itemHandler, i);
                if (ammoStack.getItem() instanceof IAmmo ammo && ammo.isAmmoOfGun(gunItem, ammoStack)) {
                    remaining -= itemHandler.extract(i, resource, remaining, transaction);
                    continue;
                }
                if (ammoStack.getItem() instanceof IAmmoBox ammoBox && ammoBox.isAmmoBoxOfGun(gunItem, ammoStack)) {
                    // 两种创造盒都是无限的，也绝不改它们的组件。
                    if (ammoBox.isCreative(ammoStack) || ammoBox.isAllTypeCreative(ammoStack)) {
                        return requestedAmount;
                    }
                    int boxAmmoCount = Math.max(0, ammoBox.getAmmoCount(ammoStack));
                    int extractCount = Math.min(boxAmmoCount, remaining);
                    if (extractCount <= 0) {
                        continue;
                    }
                    ItemStack expected = ammoStack.copy();
                    // 有限弹药盒必须走受支持的整格替换；通用「抽出→改→放回」在拒绝时会丢盒。
                    if (!canReplaceBox(itemHandler, owner, i, expected)) {
                        continue;
                    }
                    int stackCount = itemHandler.getAmountAsInt(i);
                    if (stackCount != 1) {
                        // 多格的弹药盒无法用一个组件表达余量，直接跳过。
                        continue;
                    }
                    int remainCount = boxAmmoCount - extractCount;
                    ItemStack replacement = expected.copy();
                    ammoBox.setAmmoCount(replacement, remainCount);
                    if (remainCount <= 0) {
                        ammoBox.setAmmoId(replacement, DefaultAssets.EMPTY_AMMO_ID);
                    }
                    if (!replaceBox(itemHandler, owner, i, expected, replacement)) {
                        continue;
                    }
                    remaining -= extractCount;
                }
            }
            if (remaining == requestedAmount) {
                // 一发都没扣到：不提交，关闭即回滚。
                return 0;
            }
            transaction.commit();
        }
        return requestedAmount - remaining;
    }

    /**
     * Offer rounds to one already-typed, finite ammo box. Returns only the rounds
     * actually installed. Like extraction, this never mutates a handler-owned stack;
     * unsupported or rejected slots are left unchanged. Callers should settle the
     * corresponding gun immediately after each successful slot replacement.
     *
     * <p>{@code ammoStackSize} and {@code boxStackLimit} are the validated ammo-index
     * stack size and configured box multiplier. Saturation prevents corrupt levels or
     * large configuration values from overflowing the integer component.</p>
     */
    public static int returnAmmoToBox(ResourceHandler<ItemResource> handler, int slot, Identifier ammoId,
                                      int ammoStackSize, int boxStackLimit, int offered) {
        return returnAmmoToBox(handler, null, slot, ammoId, ammoStackSize, boxStackLimit, offered);
    }

    public static int returnAmmoToBox(ResourceHandler<ItemResource> handler, @Nullable Player owner, int slot,
                                      Identifier ammoId, int ammoStackSize, int boxStackLimit, int offered) {
        if (offered <= 0 || ammoId == null || ammoStackSize <= 0 || boxStackLimit <= 0
                || slot < 0 || slot >= handler.size()) {
            return 0;
        }
        ItemStack borrowed = ItemUtil.getStack(handler, slot);
        // Malformed stacks of several boxes cannot safely represent a single component count.
        if (borrowed.isEmpty() || borrowed.getCount() != 1 || !(borrowed.getItem() instanceof IAmmoBox box)) {
            return 0;
        }
        ItemStack expected = borrowed.copy();
        if (box.isCreative(expected) || box.isAllTypeCreative(expected) || !ammoId.equals(box.getAmmoId(expected))) {
            return 0;
        }
        int stored = box.getAmmoCount(expected);
        long multiplier = 1L + box.getAmmoLevel(expected);
        if (stored < 0 || multiplier <= 0 || !canReplaceBox(handler, owner, slot, expected)) {
            return 0;
        }
        long base = Math.min(Integer.MAX_VALUE, (long) ammoStackSize * boxStackLimit);
        long capacity = Math.min(Integer.MAX_VALUE, base * multiplier);
        int accepted = (int) Math.min(offered, Math.max(0L, capacity - stored));
        if (accepted == 0) {
            return 0;
        }
        ItemStack replacement = expected.copy();
        box.setAmmoCount(replacement, stored + accepted);
        // An addon box may clamp or refuse writes; do not credit a change it did not make.
        if (replacement.getCount() != 1 || box.isCreative(replacement) || box.isAllTypeCreative(replacement)
                || !ammoId.equals(box.getAmmoId(replacement)) || box.getAmmoCount(replacement) != stored + accepted) {
            return 0;
        }
        return replaceBox(handler, owner, slot, expected, replacement) ? accepted : 0;
    }

    private static boolean canReplaceBox(ResourceHandler<ItemResource> handler, Player owner, int slot, ItemStack expected) {
        if (handler instanceof AmmoBoxSlotHandler boxes) {
            return boxes.canReplaceAmmoBox(slot, expected.copy());
        }
        Inventory inventory = vanillaPlayerInventory(handler, owner);
        return inventory != null && slot < inventory.getContainerSize()
                && ItemStack.matches(inventory.getItem(slot), expected);
    }

    private static boolean replaceBox(ResourceHandler<ItemResource> handler, Player owner, int slot, ItemStack expected, ItemStack replacement) {
        if (handler instanceof AmmoBoxSlotHandler boxes) {
            return boxes.replaceAmmoBox(slot, expected.copy(), replacement);
        }
        Inventory inventory = vanillaPlayerInventory(handler, owner);
        if (inventory == null || slot >= inventory.getContainerSize()
                || !ItemStack.matches(inventory.getItem(slot), expected)) {
            return false;
        }
        inventory.setItem(slot, replacement);
        // 资源层包装不会替我们调 setChanged；库存同步与客户端计数缓存的版本号都靠它。
        inventory.setChanged();
        return true;
    }

    /**
     * 只有<b>已知的</b>原版玩家背包包装才允许隐式整格替换。
     *
     * <p>26.2 的 {@link VanillaContainerWrapper} 没有公开 {@code getContainer()}
     * （1.21.11 的 {@code InvWrapper#getInv} 也没有等价物），所以这里不给任意
     * handler 猜一个可写路径，而是显式识别「包装的就是玩家背包」这一种情况：
     * 逐个槽位比对 {@link ItemUtil} 读出的栈与背包里的栈，全部相等才认。</p>
     *
     * <p>其它 handler 想支持弹药盒整格替换，必须实现 {@link AmmoBoxSlotHandler}
     * ——这正是 1.2 定下的受体契约，不允许靠 {@code setStackInSlot} 之类的
     * 通用 setter 蒙混过关。</p>
     */
    private static Inventory vanillaPlayerInventory(ResourceHandler<ItemResource> handler, @Nullable Player player) {
        if (player == null || handler.size() != PLAYER_INVENTORY_SLOTS) {
            return null;
        }
        Inventory inventory = player.getInventory();
        if (inventory.getContainerSize() != PLAYER_INVENTORY_SLOTS) {
            return null;
        }
        for (int slot = 0; slot < PLAYER_INVENTORY_SLOTS; slot++) {
            if (!ItemStack.matches(ItemUtil.getStack(handler, slot), inventory.getItem(slot))) {
                return null;
            }
        }
        return inventory;
    }
}
