package com.tacz.guns.client.input;

import net.neoforged.neoforge.client.event.InputEvent;
import com.mojang.blaze3d.platform.InputConstants;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.block.AmmoStorageBlock;
import com.tacz.guns.block.GunDisplayCaseBlock;
import com.tacz.guns.client.gui.overlay.DisplayCaseLockHint;
import com.tacz.guns.config.util.InteractKeyConfigRead;
import com.tacz.guns.network.message.ClientMessageAmmoStorageInteract;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.lwjgl.glfw.GLFW;

import static com.tacz.guns.util.InputExtraCheck.isInGame;

/**
 * 「互动键」：对枪械可交互的方块/实体执行一次原版 use，另加 1.2.0 的弹药储罐远程交互
 * 与展示柜上锁提示。
 */
public class InteractKey {
    public static final KeyMapping INTERACT_KEY = new KeyMapping("key.tacz.interact.desc",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_O,
            TaCZKeyCategory.TACZ);

    public static void onInteractKeyPress(InputEvent.Key event) {
        if (isInGame() && event.getAction() == GLFW.GLFW_PRESS
                && INTERACT_KEY.matches(new net.minecraft.client.input.KeyEvent(
                        event.getKey(), event.getScanCode(), event.getModifiers()))) {
            doInteractLogic(false);
        }
    }

    public static void onInteractMousePress(InputEvent.MouseButton.Post event) {
        if (isInGame() && event.getAction() == GLFW.GLFW_PRESS
                && INTERACT_KEY.matchesMouse(new net.minecraft.client.input.MouseButtonEvent(0.0, 0.0,
                        new net.minecraft.client.input.MouseButtonInfo(event.getButton(), event.getModifiers())))) {
            doInteractLogic(false);
        }
    }

    public static boolean onInteractControllerPress(boolean isPress) {
        return isPress && isInGame() && doInteractLogic(true);
    }

    /**
     * 26.2 里 Friends 与 Interact 默认都是 O 键。
     *
     * <p>只有当「当前准星真正指向一个本键可用的目标」时才让出这个全局快捷键 ——
     * 让出只是不拦，真正的分发仍由本类的事件入口负责。</p>
     */
    public static boolean hasWorldTarget(InputConstants.Key key) {
        if (INTERACT_KEY.isUnbound() || !INTERACT_KEY.matches(key) || !isInGame()) {
            return false;
        }
        var mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null || player.isSpectator() || !IGun.mainHandHoldGun(player)) {
            return false;
        }
        if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
            var block = player.level().getBlockState(hit.getBlockPos());
            return block.getBlock() instanceof AmmoStorageBlock || InteractKeyConfigRead.canInteractBlock(block);
        }
        return mc.hitResult instanceof EntityHitResult hit && InteractKeyConfigRead.canInteractEntity(hit.getEntity());
    }

    /** 互动键是否与某个原版绑定（通常是 {@code keyUse}）绑在同一个物理键上。 */
    public static boolean sharesUseBinding(KeyMapping use) {
        return !use.isUnbound()
                && use.getKey().equals(INTERACT_KEY.getKey());
    }

    // 仅用于下面那次同步、白名单内的 startUseItem 调用。手柄（或鼠标重绑）触发原版 use 时，
    // 键盘映射的 down 标志不一定被置起 —— 靠这个标志把「我们自己发起的 use」区分出来。
    private static boolean dispatchingUse;

    public static boolean isDispatchingUse() {
        return dispatchingUse;
    }

    private static void use(Minecraft mc) {
        boolean previous = dispatchingUse;
        dispatchingUse = true;
        try {
            mc.startUseItem();
        } finally {
            dispatchingUse = previous;
        }
    }

    static boolean doInteractLogic(boolean controller) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || player.isSpectator() || !IGun.mainHandHoldGun(player)) {
            return false;
        }
        // 互动键与「使用键」绑在同一物理键时，原版 use 已经会跑一遍，别再发第二次。
        boolean vanillaUse = !controller && sharesUseBinding(mc.options.keyUse);
        if (mc.hitResult instanceof BlockHitResult blockHitResult
                && blockHitResult.getType() == HitResult.Type.BLOCK) {
            interactBlock(blockHitResult, player, mc, vanillaUse);
            return true;
        }
        if (mc.hitResult instanceof EntityHitResult entityHitResult) {
            if (!vanillaUse && InteractKeyConfigRead.canInteractEntity(entityHitResult.getEntity())) {
                use(mc);
            }
            return true;
        }
        return false;
    }

    private static void interactBlock(BlockHitResult blockHitResult, LocalPlayer player, Minecraft mc,
                                      boolean vanillaUse) {
        BlockPos blockPos = blockHitResult.getBlockPos();
        BlockState block = player.level().getBlockState(blockPos);
        if (block.getBlock() instanceof GunDisplayCaseBlock && block.getValue(GunDisplayCaseBlock.LOCKED)) {
            DisplayCaseLockHint.show(mc, true);
        }
        if (block.getBlock() instanceof AmmoStorageBlock) {
            // 弹药储罐的交互由服务端裁决（谁能开、怎么开全在 ServerMessage 一侧），
            // 客户端只负责把「对着哪个储罐按了互动键」送上去。
            ClientPacketDistributor.sendToServer(new ClientMessageAmmoStorageInteract(blockPos));
            return;
        }
        if (!vanillaUse && InteractKeyConfigRead.canInteractBlock(block)) {
            use(mc);
        }
    }
}
