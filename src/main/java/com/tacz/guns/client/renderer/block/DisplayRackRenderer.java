package com.tacz.guns.client.renderer.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tacz.guns.block.GunDisplayCaseBlock;
import com.tacz.guns.block.GunDisplayCaseSlotHelper;
import com.tacz.guns.block.GunPegboardSlotHelper;
import com.tacz.guns.block.entity.DisplayRackBlockEntity;
import com.tacz.guns.config.client.RenderConfig;
import com.tacz.guns.config.util.GunPegboardItemConfigRead;
import com.tacz.guns.item.GunPegboardItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * 展示架（挂板 / 展示柜）方块实体渲染器。NeoForge 1.21.11 移植：姊妹 {@code DisplayRackRenderer} 核心
 * （extractRenderState / submit / previewSlot / getViewDistance / shouldRenderOffScreen）逐段移植，
 * 使用姊妹同款 vanilla 1.21.9+ BER API（{@code BlockEntityRenderState}/{@code extractRenderState}/{@code submit}/
 * {@code ItemStackRenderState}/{@code updateForTopItem}，与 target {@code StatueRenderer} 同构）。
 *
 * <p><b>剥离姊妹光探针系统</b>：姊妹 {@code RackSurfaceLight}/{@code WorldFlashFrame}/{@code RackPreviewCollector}
 * （target 无此基础设施，339L）未移植——槽位照明回退为 {@code glowing ? FULL_BRIGHT : lightCoords}，
 * 预览槽直接用 {@code collector}（无 {@code RackPreviewCollector.wrap}）。故挂板面光溢出 / 逐槽探针光 /
 * 预览半透效果未生效（OPEN）；枪物品本体定位/旋转/缩放/染色存储正常渲染。
 */
public class DisplayRackRenderer<T extends DisplayRackBlockEntity> implements BlockEntityRenderer<T, DisplayRackRenderer.State> {
    public DisplayRackRenderer(BlockEntityRendererProvider.Context context) {}

    private record Slot(int index, Direction facing, int rotation, ItemStackRenderState item, boolean preview) {}

    public static class State extends BlockEntityRenderState {
        private final List<Slot> slots = new ArrayList<>();
        private boolean glowing;
    }

    @Override public State createRenderState() { return new State(); }

    @Override public void extractRenderState(T rack, State state, float partialTick, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderState.extractBase(rack, state, overlay);
        state.slots.clear();
        state.glowing = rack.isGlowing();
        var level = rack.getLevel();
        if (level == null) return;
        var mc = Minecraft.getInstance();
        var resolver = mc.getItemModelResolver();
        int preview = previewSlot(rack, mc.player, mc.hitResult);
        for (int i = 0; i < rack.slotCount(); ++i) {
            var stack = rack.getItem(i);
            if (i == preview) stack = mc.player.getMainHandItem().copyWithCount(1);
            else if (stack.isEmpty()) continue;
            var item = new ItemStackRenderState();
            resolver.updateForTopItem(item, stack, ItemDisplayContext.FIXED, level, null, i);
            state.slots.add(new Slot(i % DisplayRackBlockEntity.SLOTS_PER_FACE, rack.getSlotFacing(rack.getBlockState(), i), rack.getRotation(i), item, i == preview));
        }
    }

    /** Use the same hit-to-cell and item eligibility rules as placement, without changing the BE or hand. */
    public static int previewSlot(DisplayRackBlockEntity rack, Player player, HitResult target) {
        if (player == null || !player.isAlive() || !player.mayBuild() || player.isSpectator() || player.isShiftKeyDown()
                || !(target instanceof BlockHitResult hit) || target.getType() != HitResult.Type.BLOCK
                || !rack.getBlockPos().equals(hit.getBlockPos()) || !GunPegboardItemConfigRead.canPlace(player.getMainHandItem())) return -1;
        var state = rack.getBlockState();
        int slot;
        if (state.getBlock() instanceof GunDisplayCaseBlock) {
            if (player.getMainHandItem().is(state.getBlock().asItem()) || state.getValue(GunDisplayCaseBlock.LOCKED)) return -1;
            slot = GunDisplayCaseSlotHelper.getSlot(state, rack.getBlockPos(), hit.getLocation());
        } else {
            var held = player.getMainHandItem();
            if (held.is(Items.DEBUG_STICK) || held.getItem() instanceof GunPegboardItem) return -1;
            slot = GunPegboardSlotHelper.getSlot(state, rack.getBlockPos(), hit.getLocation());
        }
        return slot >= 0 && rack.getItem(slot).isEmpty() ? slot : -1;
    }

    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        int light = state.glowing ? LightTexture.FULL_BRIGHT : state.lightCoords;
        for (var slot : state.slots) {
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(180 - slot.facing.get2DDataValue() * 90));
            pose.translate((slot.index % 4 + 0.5) / 4 - 0.5, (slot.index / 4 + 0.5) / 4 - 0.5, 0.25);
            pose.mulPose(Axis.ZP.rotationDegrees(slot.rotation * 45));
            pose.scale(0.5f, 0.5f, 0.5f);
            slot.item.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
    }

    @Override public int getViewDistance() { return RenderConfig.TARGET_RENDER_DISTANCE.get(); }
    @Override public boolean shouldRenderOffScreen() { return true; }
}
