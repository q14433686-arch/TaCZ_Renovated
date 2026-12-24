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
 * 展示架（挂板 / 展示柜）交互事件。NeoForge 1.21.11 移植：姊妹 {@code DisplayRackInteractions} 逻辑逐段移植
 * （{@code use} 锁和弦 / {@code attack} 单格移除），注册由 Fabric {@code UseBlockCallback}/{@code AttackBlockCallback}
 * 改为 NeoForge {@link PlayerInteractEvent.RightClickBlock}/{@link PlayerInteractEvent.LeftClickBlock}
 * （{@code @EventBusSubscriber} + {@code @SubscribeEvent}，与 target {@code PreventGunClick} 同模式）。
 *
 * <p><b>NeoForge 适配</b>：姊妹 {@code use} 取 {@code BlockHitResult}（仅用 {@code getBlockPos()}）；RightClickBlock
 * 事件提供 {@code BlockPos}，故 {@code use} 签名适配为 {@code BlockPos}（游戏语义同）。{@code attack} 签名
 * (Player,Level,Hand,BlockPos,Direction) 与 LeftClickBlock 一致，逐字保留。</p>
 *
 * <p><b>API 证据</b>（javap {@code neoforge-21.11.45.jar}）：{@code PlayerEvent#getEntity()} 协变覆写返回
 * {@code Player}；{@code PlayerInteractEvent#getPos()→BlockPos}/{@code getFace()→Direction}/{@code getLevel()→Level}/
 * {@code getHand()→InteractionHand}；{@code LeftClickBlock}/{@code RightClickBlock} implements {@code ICancellableEvent}
 * （{@code setCanceled}/{@code isCanceled}）。{@code Player#blockInteractionRange()}/{@code isWithinBlockInteractionRange(BlockPos,double)}
 * 为 vanilla（javap 证实）；{@code Player#pick} 姊妹同 MC 编译证实。</p>
 *
 * <p><b>边界</b>：{@code attack} 单格移除为功能必需（方块 {@code interact} §3av/§3aw 只放置/旋转，不移除）。
 * {@code use} 锁和弦针对「潜行+副手持物时 vanilla 抑制方块 use」边缘情形；RightClickBlock 是否在该情形触发
 * <b>未实机验证（OPEN）</b>。与 {@code PreventGunClick} 排序：持枪时 LeftClickBlock 被取消，{@code onLeftClickBlock}
 * 经 {@code isCanceled()} 跳过（持枪不移除挂板物品，符合预期）。</p>
 */
@EventBusSubscriber(modid = GunMod.MOD_ID)
public final class DisplayRackInteractions {
    private DisplayRackInteractions() {}

    // Vanilla suppresses block use when sneaking with an item in the off hand. Handle that one lock chord.
    public static InteractionResult use(Player player, Level level, InteractionHand hand, BlockPos pos) {
        if (hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown() || player.getMainHandItem().getItem() instanceof IGun
                || !(player.getOffhandItem().getItem() instanceof IGun) || player.isSpectator() || !player.isAlive()) return InteractionResult.PASS;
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

    @SubscribeEvent(receiveCanceled = true)
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.isCanceled()) return; // PreventGunClick：持枪取消攻击
        InteractionResult r = attack(event.getEntity(), event.getLevel(), InteractionHand.MAIN_HAND, event.getPos(), event.getFace());
        if (r == InteractionResult.SUCCESS || r == InteractionResult.CONSUME) event.setCanceled(true);
    }

    @SubscribeEvent(receiveCanceled = true)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.isCanceled()) return;
        InteractionResult r = use(event.getEntity(), event.getLevel(), InteractionHand.MAIN_HAND, event.getPos());
        if (r == InteractionResult.SUCCESS || r == InteractionResult.CONSUME) event.setCanceled(true);
    }
}
