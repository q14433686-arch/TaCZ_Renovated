package me.xjqsh.lrtactical.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import net.neoforged.neoforge.client.event.InputEvent;
import me.xjqsh.lrtactical.api.item.IMeleeWeapon;
import me.xjqsh.lrtactical.api.melee.MeleeAction;
import me.xjqsh.lrtactical.init.ModCapabilities;
import me.xjqsh.lrtactical.network.ClientMessagePrepareMeleeAttack;
import com.tacz.guns.network.NetworkHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

import static com.tacz.guns.util.InputExtraCheck.isInGame;

/**
 * 近战的客户端输入与预测。复用原版攻击/使用键的当前绑定，支持鼠标和键盘；
 * TaCZ 交互键优先。同一击只从原始按键边沿发送一次，真实索敌与伤害在服务端。
 * 按住攻击键可在冷却后连续轻击；早按只保留一击并在换槽/换玩家时取消。
 */
public final class MeleeAttackKeys {
    /**
     * 客户端早按缓冲：冷却只剩这么多 tick 时按下的键，等冷却结束立即出手，而不是吞掉。
     * 连点时节奏因此稳定，不会因为某一下点早了几十毫秒就整拍丢失。必须小于服务端的
     * {@link me.xjqsh.lrtactical.capability.CombatProperties#SERVER_INPUT_BUFFER_TICKS}，
     * 留出网络延迟的余量。
     */
    public static final int CLIENT_INPUT_BUFFER_TICKS = 3;

    // Bind auto-repeat to the exact key, player, slot and weapon at the press.
    // A rebind, reconnect or slot change must not attack with a newly held item.
    private record HeldAttack(InputConstants.Key key, ItemStack stack, int slot, LocalPlayer player) { }
    private record QueuedAttack(MeleeAction action, InputConstants.Key key, ItemStack stack, int slot, LocalPlayer player) { }
    private static HeldAttack heldAttack;
    private static QueuedAttack queued;

    private MeleeAttackKeys() {
    }

    /** Release is observed in Pre even if another listener cancels the mouse event. */
    public static void onMouseButtonPre(InputEvent.MouseButton.Pre event) {
        if (event.getAction() == InputConstants.RELEASE) {
            release(InputConstants.Type.MOUSE.getOrCreate(event.getButton()));
        }
    }

    /** Only accepted mouse presses reach Post; an earlier cancellation must not start auto-repeat. */
    public static void onMousePress(InputEvent.MouseButton.Post event) {
        dispatch(InputConstants.Type.MOUSE.getOrCreate(event.getButton()), event.getAction());
    }

    /** Keyboard events are delivered at TAIL and cannot be cancelled. */
    public static void onKeyboard(InputEvent.Key event) {
        dispatch(InputConstants.Type.KEYBOARD.getOrCreate(event.getKey()), event.getAction());
    }

    private static void release(InputConstants.Key key) {
        if (heldAttack != null && key.equals(heldAttack.key())) {
            heldAttack = null;
        }
    }

    private static boolean matches(KeyMapping mapping, InputConstants.Key key) {
        return !mapping.isUnbound() && mapping.matches(key);
    }

    private static void dispatch(InputConstants.Key key, int action) {
        if (action == InputConstants.RELEASE) {
            release(key);
            return;
        }
        if (action != InputConstants.PRESS || !isInGame()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        var interact = com.tacz.guns.client.input.InteractKey.INTERACT_KEY;
        if (matches(interact, key) || interact.isDown()
                || com.tacz.guns.client.input.InteractKey.isDispatchingUse()) {
            heldAttack = null;
            queued = null;
            return;
        }
        if (matches(mc.options.keyAttack, key)) {
            LocalPlayer player = mc.player;
            if (player != null && player.getMainHandItem().getItem() instanceof IMeleeWeapon) {
                heldAttack = new HeldAttack(key, player.getMainHandItem().copy(),
                        player.getInventory().getSelectedSlot(), player);
            }
            tryAttack(MeleeAction.LEFT);
        } else if (matches(mc.options.keyUse, key)) {
            tryAttack(MeleeAction.RIGHT);
        }
    }

    /**
     * 每个客户端 tick 末尾（玩家 tick 已经把冷却减过）：
     * <ol>
     *   <li>执行早按缓冲里的那一击；</li>
     *   <li>按住攻击键时，冷却一到就继续轻击。</li>
     * </ol>
     */
    public static void onClientTick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || !isInGame() || !(player.getMainHandItem().getItem() instanceof IMeleeWeapon)) {
            queued = null;
            heldAttack = null;
            return;
        }
        // Interaction takes priority over attack, including the buffered/held path.
        // Discard the queued action rather than unexpectedly attacking after interaction ends.
        if (com.tacz.guns.client.input.InteractKey.INTERACT_KEY.isDown()
                || com.tacz.guns.client.input.InteractKey.isDispatchingUse()) {
            queued = null;
            heldAttack = null;
            return;
        }
        if (heldAttack != null && (heldAttack.player() != player
                || heldAttack.slot() != player.getInventory().getSelectedSlot()
                || !(heldAttack.stack().getItem() instanceof IMeleeWeapon heldWeapon)
                || !heldWeapon.isSame(heldAttack.stack(), player.getMainHandItem())
                || !matches(mc.options.keyAttack, heldAttack.key())
                || com.tacz.guns.client.input.InteractKey.sharesBinding(mc.options.keyAttack))) {
            heldAttack = null;
        }
        var combat = ModCapabilities.combatProperties(player);
        boolean firedQueued = false;
        if (queued != null) {
            int coolDown = combat.getCoolDownTick();
            KeyMapping mapping = queued.action() == MeleeAction.LEFT ? mc.options.keyAttack : mc.options.keyUse;
            if (queued.player() != player || queued.slot() != player.getInventory().getSelectedSlot()
                    || !(queued.stack().getItem() instanceof IMeleeWeapon weapon)
                    || !weapon.isSame(queued.stack(), player.getMainHandItem())
                    || !matches(mapping, queued.key())
                    || com.tacz.guns.client.input.InteractKey.sharesBinding(mapping)
                    || coolDown > CLIENT_INPUT_BUFFER_TICKS) {
                queued = null;
            } else if (coolDown <= 0) {
                MeleeAction action = queued.action();
                queued = null;
                firedQueued = true;
                tryAttack(action);
            }
        }
        // A held press only repeats at cooldown boundaries, never once again in the same tick as a queued action.
        if (!firedQueued && heldAttack != null && queued == null && combat.getCoolDownTick() <= 0) {
            tryAttack(MeleeAction.LEFT);
        }
    }

    /**
     * 发起一次攻击。
     *
     * <p>客户端先自行走一遍 {@code preAttack}：
     * 一来做本地冷却判断（避免冷却中疯狂发包），
     * 二来触发前冲位移与挥手动画。真实伤害由服务端结算。
     */
    private static void tryAttack(MeleeAction action) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || player.isSpectator() || mc.gameMode == null) {
            return;
        }
        // LrClickBlocker explicitly lets the interaction key (and a shared use
        // binding) through. The raw mouse listener must make the same decision,
        // otherwise one interaction also sends a server-authoritative attack.
        if (com.tacz.guns.client.input.InteractKey.INTERACT_KEY.isDown()
                || com.tacz.guns.client.input.InteractKey.isDispatchingUse()
                || com.tacz.guns.client.input.InteractKey.sharesBinding(
                        action == MeleeAction.LEFT ? mc.options.keyAttack : mc.options.keyUse)) {
            queued = null;
            return;
        }
        ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof IMeleeWeapon weapon)) {
            return;
        }
        if (!weapon.canAttack(player, stack, action)) {
            return;
        }

        var combat = ModCapabilities.combatProperties(player);
        if (combat.getCoolDownTick() > 0) {
            if (combat.getCoolDownTick() <= CLIENT_INPUT_BUFFER_TICKS) {
                KeyMapping mapping = action == MeleeAction.LEFT ? mc.options.keyAttack : mc.options.keyUse;
                queued = new QueuedAttack(action, mapping.getKey(), stack.copy(),
                        player.getInventory().getSelectedSlot(), player);
            }
            return;
        }

        var origin = player.getEyePosition();
        var direction = player.getLookAngle().normalize();

        // 客户端本地状态机：进入冷却 + 排前冲位移
        if (!combat.preAttack(action, origin, direction)) {
            return;
        }
        // 先触发 LRTactical 内容包里的攻击动画。
        //
        // 对照上游 1.21.1 的 AttackKeys：preAttack 成功后会立即
        // renderer.triggerAnimation(stack, "attack_left"/"attack_right")，再 swing 手臂。
        // 本移植此前只做了冷却/位移/发包/vanilla swing，漏掉了这一句；所以 draw、inspect
        // 这类由其它输入触发的动画正常，唯独左右键攻击没有内容包动作。
        triggerAttackAnimation(stack, action);
        // 第三人称（PAL）攻击动画。preAttack 已经自增过计数，减 1 得到与服务端广播一致的 combo
        me.xjqsh.lrtactical.client.animation.LrThirdPersonAnimation.onAttack(
                player, action, combat.getActionCount(action) - 1);
        // 通知服务端做权威结算。先确保服务端知道当前选中格（上游同）：
        // 刚切到这把武器的同一 tick 出手时，否则服务端会按旧物品判定并拒绝。
        mc.gameMode.ensureHasSentCarriedItem();
        NetworkHandler.sendToServer(new ClientMessagePrepareMeleeAttack(action, origin, direction));
        // 挥手动画（纯表现）
        // 26.3: swing(hand) 单参重载已删，签名变为 swing(hand, SwingAnimation, boolean)。
        // 这里是近战物品的表现性挥手，取主手物品自己的攻击动画（与 vanilla
        // Minecraft#startAttack 的取法一致）；第三参 sendToSwingingEntity=false
        // 同 vanilla 客户端侧的一贯传法 —— 本调用在客户端，服务端的权威结算由
        // 上一行的 ClientMessagePrepareMeleeAttack 负责，不靠这次挥手同步。
        player.swing(InteractionHand.MAIN_HAND,
                player.getItemInHand(InteractionHand.MAIN_HAND).getAttackAnimation(), false);
    }

    private static void triggerAttackAnimation(ItemStack stack, MeleeAction action) {
        var renderer = com.tacz.guns.client.renderer.item.BuiltinItemRendererRegistry.INSTANCE.get(stack.getItem());
        if (renderer instanceof com.tacz.guns.client.renderer.item.AnimateGeoItemRenderer<?, ?> animated) {
            animated.triggerAnimation(stack, action.getId());
        }
    }
}
