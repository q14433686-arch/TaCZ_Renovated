package com.tacz.guns.event;

import com.tacz.guns.GunMod;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.block.GunDisplayCaseBlock;
import com.tacz.guns.block.GunDisplayCaseSlotHelper;
import com.tacz.guns.block.GunPegboardBlock;
import com.tacz.guns.block.GunPegboardSlotHelper;
import com.tacz.guns.block.entity.DisplayRackBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * 1.2.0 在姊妹线由 TaCZFabric 挂到 Fabric 的 AttackBlockCallback / UseBlockCallback；
 * 本线换成 NeoForge 的 {@link PlayerInteractEvent}：
 * <ul>
 *   <li>右键：取消后双端都直接返回 {@code cancellationResult}，与 Fabric 的非 PASS 返回一致。</li>
 *   <li>左键：客户端取消后仍会发出 {@code START_DESTROY_BLOCK}（对应姊妹线客户端返回 SUCCESS），
 *       但不再调用 {@code Block#attack}、也不再开始挖掘；服务端取消后整段破坏流程被跳过。</li>
 * </ul>
 */
@EventBusSubscriber(modid = GunMod.MOD_ID)
public final class DisplayRackInteractions {
    private DisplayRackInteractions() {}

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        InteractionResult result = use(player, player.level(), event.getHand(), event.getHitVec());
        if (result == InteractionResult.PASS) {
            return;
        }
        event.setCancellationResult(result);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        // 服务端对 STOP / ABORT 也会再发事件；取物只在按下那一刻（START）做一次。
        if (event.getAction() != PlayerInteractEvent.LeftClickBlock.Action.START) {
            return;
        }
        Player player = event.getEntity();
        InteractionResult result = attack(player, player.level(), event.getHand(), event.getPos(), event.getFace());
        if (result == InteractionResult.PASS) {
            return;
        }
        event.setCanceled(true);
    }

    // Vanilla suppresses block use when sneaking with an item in the off hand. Handle that one lock chord.
    public static InteractionResult use(Player player, Level level, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || player.getMainHandItem().getItem() instanceof IGun
                || !(player.getOffhandItem().getItem() instanceof IGun) || player.isSpectator() || !player.isAlive()) return InteractionResult.PASS;
        var pos = hit.getBlockPos();
        if (!player.mayBuild() || !player.isWithinBlockInteractionRange(pos, 0) || !level.hasChunkAt(pos)) return InteractionResult.PASS;
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof GunDisplayCaseBlock cabinet) || !level.mayInteract(player, pos)) return InteractionResult.PASS;
        cabinet.toggleLockFromInteraction(level, pos, state, player);
        return level.isClientSide() ? InteractionResult.SUCCESS : InteractionResult.CONSUME;
    }

    public static InteractionResult attack(Player player, Level level, InteractionHand hand, BlockPos pos, Direction face) {
        if (hand != InteractionHand.MAIN_HAND || player.isSpectator() || !player.isAlive() || player.getMainHandItem().is(Items.DEBUG_STICK)) return InteractionResult.PASS;
        if (!level.hasChunkAt(pos)) return InteractionResult.PASS;
        var state = level.getBlockState(pos);
        boolean cabinet = state.getBlock() instanceof GunDisplayCaseBlock;
        if (!(cabinet || state.getBlock() instanceof GunPegboardBlock) || cabinet && state.getValue(GunDisplayCaseBlock.LOCKED)) return InteractionResult.PASS;
        if (!player.mayBuild() || !level.mayInteract(player, pos) || !player.isWithinBlockInteractionRange(pos, 0)) return InteractionResult.PASS;
        // Attack packets don't carry a trustworthy hit location. Select the cell with the player's actual pick.
        if (!(player.pick(player.blockInteractionRange(), 1f, false) instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK || !pos.equals(hit.getBlockPos())) return InteractionResult.PASS;
        int slot = cabinet ? GunDisplayCaseSlotHelper.getSlot(state, pos, hit.getLocation()) : GunPegboardSlotHelper.getSlot(state, pos, hit.getLocation());
        if (!(level.getBlockEntity(pos) instanceof DisplayRackBlockEntity rack) || rack.getItem(slot).isEmpty()) return InteractionResult.PASS;
        if (level.isClientSide()) return InteractionResult.SUCCESS; // send START_DESTROY_BLOCK; FAIL here would swallow it
        if (rack.removeItem(slot, !player.isCreative() || player.isShiftKeyDown())) {
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1f, 1f);
        }
        return InteractionResult.CONSUME;
    }
}
