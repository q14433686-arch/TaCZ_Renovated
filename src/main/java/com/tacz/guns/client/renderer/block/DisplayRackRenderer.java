package com.tacz.guns.client.renderer.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.tacz.guns.block.entity.DisplayRackBlockEntity;
import com.tacz.guns.block.entity.GunPegboardBlockEntity;
import com.tacz.guns.client.render.light.RackSurfaceLight;
import com.tacz.guns.client.render.light.WorldFlashFrame;
import net.minecraft.world.level.block.state.BlockState;
import com.tacz.guns.config.client.RenderConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Vanilla 26.3 item model extraction (including modded FIXED renderers) for both display blocks. */
public class DisplayRackRenderer<T extends DisplayRackBlockEntity> implements BlockEntityRenderer<T, DisplayRackRenderer.State> {
    public DisplayRackRenderer(BlockEntityRendererProvider.Context context) {}
    private record Slot(int index, Direction facing, int rotation, ItemStackRenderState item, boolean preview) {}
    private record SlotLight(Direction facing, int block) {}
    public static class State extends BlockEntityRenderState {
        private final List<Slot> slots = new ArrayList<>();
        private boolean glowing;
        private BlockState modelState;
        private int dye;
    }
    /** Per-rack immutable result; it contains no level or mutable ray budget. */
    public static final class Flash {
        private final RackSurfaceLight.Snapshot surface;
        private final List<SlotLight> slots;
        private Flash(RackSurfaceLight.Snapshot surface, List<SlotLight> slots) {
            this.surface = surface;
            this.slots = List.copyOf(slots);
        }
        private int light(int index, Direction facing, int ambient) {
            if (index >= slots.size() || slots.get(index).facing != facing) return ambient;
            return WorldFlashFrame.raiseBlockLight(ambient, slots.get(index).block);
        }
    }
    @Override public State createRenderState() { return new State(); }

    /** Called after vanilla has extracted all block entities, in their original submit order. */
    public static Flash extractFlash(State state, WorldFlashFrame.Sampler sampler, Vec3 camera) {
        var surface = RackSurfaceLight.extract(sampler, state.modelState, state.blockPos, state.dye, camera);
        var lights = new ArrayList<SlotLight>(state.slots.size());
        int light = state.glowing ? LightCoordsUtil.FULL_BRIGHT : state.lightCoords;
        Direction previous = null;
        for (var slot : state.slots) {
            if (!state.glowing && slot.facing != previous) {
                light = sampler.rackSlotLight(state.lightCoords, state.blockPos, slot.facing);
                previous = slot.facing;
            }
            lights.add(new SlotLight(slot.facing, LightCoordsUtil.block(light)));
        }
        return new Flash(surface, lights);
    }

    @Override public void extractRenderState(T rack, State state, float partialTick, Vec3 cameraPos, ModelFeatureRenderer.CrumblingOverlay overlay) {
        BlockEntityRenderState.extractBase(rack, state, overlay);
        state.slots.clear();
        state.glowing = rack.isGlowing();
        state.modelState = rack.getBlockState();
        state.dye = rack instanceof GunPegboardBlockEntity board ? board.getColor() : -1;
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
    public static int previewSlot(DisplayRackBlockEntity rack, net.minecraft.world.entity.player.Player player, net.minecraft.world.phys.HitResult target) {
        if (player == null || !player.isAlive() || !player.mayBuild() || player.isSpectator() || player.isShiftKeyDown()
                || !(target instanceof net.minecraft.world.phys.BlockHitResult hit) || target.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK
                || !rack.getBlockPos().equals(hit.getBlockPos()) || !com.tacz.guns.config.util.GunPegboardItemConfigRead.canPlace(player.getMainHandItem())) return -1;
        var state = rack.getBlockState();
        int slot;
        if (state.getBlock() instanceof com.tacz.guns.block.GunDisplayCaseBlock) {
            if (player.getMainHandItem().is(state.getBlock().asItem()) || state.getValue(com.tacz.guns.block.GunDisplayCaseBlock.LOCKED)) return -1;
            slot = com.tacz.guns.block.GunDisplayCaseSlotHelper.getSlot(state, rack.getBlockPos(), hit.getLocation());
        } else {
            var held = player.getMainHandItem();
            if (held.is(net.minecraft.world.item.Items.DEBUG_STICK) || held.getItem() instanceof com.tacz.guns.item.GunPegboardItem) return -1;
            slot = com.tacz.guns.block.GunPegboardSlotHelper.getSlot(state, rack.getBlockPos(), hit.getLocation());
        }
        return slot >= 0 && rack.getItem(slot).isEmpty() ? slot : -1;
    }

    @Override public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        var frame = WorldFlashFrame.current();
        var flash = frame == null ? null : frame.rack(state);
        if (flash != null) RackSurfaceLight.submit(flash.surface, frame, pose, collector);
        int index = 0;
        for (var slot : state.slots) {
            int light = state.glowing ? LightCoordsUtil.FULL_BRIGHT : state.lightCoords;
            if (flash != null && !state.glowing) light = flash.light(index, slot.facing, light);
            index++;
            pose.pushPose();
            pose.translate(0.5, 0.5, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(180 - slot.facing.get2DDataValue() * 90));
            pose.translate((slot.index % 4 + 0.5) / 4 - 0.5, (slot.index / 4 + 0.5) / 4 - 0.5, 0.25);
            pose.mulPose(Axis.ZP.rotationDegrees(slot.rotation * 45));
            pose.scale(0.5f, 0.5f, 0.5f);
            slot.item.submit(pose, slot.preview ? new RackPreviewCollector(collector) : collector, light, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
    }

    @Override public int getViewDistance() { return RenderConfig.TARGET_RENDER_DISTANCE.get(); }
    @Override public boolean shouldRenderOffScreen() { return true; }
}
