package com.tacz.guns.event;

import com.tacz.guns.GunMod;
import com.tacz.guns.api.item.IAmmoBox;
import com.tacz.guns.block.AmmoStorageBlock;
import com.tacz.guns.block.entity.AmmoStorageBlockEntity;
import com.tacz.guns.util.AmmoStorageInteractionHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * 潜行+弹药盒右键弹药库 -> 卸载弹药盒。姊妹线 AmmoStorageInteractionEvent.onRightClickBlock 是静态 helper
 * （由姊妹事件处理器调用）；NeoForge 按 DisplayRackInteractions 模式合并为 @EventBusSubscriber +
 * @SubscribeEvent RightClickBlock，经 isCanceled() 跳过（PreventGunClick 等已取消的事件）。
 */
@EventBusSubscriber(modid = GunMod.MOD_ID)
public final class AmmoStorageInteractionEvent {
    private AmmoStorageInteractionEvent() {}

    @SubscribeEvent(receiveCanceled = true)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.isCanceled()) return;
        Player player = event.getEntity();
        Level level = event.getLevel();
        InteractionHand hand = event.getHand();
        if (!player.isShiftKeyDown() || hand != InteractionHand.MAIN_HAND) {
            return;
        }
        ItemStack held = player.getItemInHand(hand);
        if (!(held.getItem() instanceof IAmmoBox ammoBox)) {
            return;
        }
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof AmmoStorageBlock)) {
            return;
        }
        if (player.isSpectator() || !player.isAlive()) return;
        if (level.isClientSide()) {
            // Server will confirm; cancel so vanilla does not also try to use the block.
            event.setCanceled(true);
            return;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof AmmoStorageBlockEntity storage)) {
            return;
        }
        InteractionResult r = AmmoStorageInteractionHelper.unloadAmmoBox(storage, held, ammoBox, player);
        if (r == InteractionResult.SUCCESS || r == InteractionResult.CONSUME) event.setCanceled(true);
    }
}