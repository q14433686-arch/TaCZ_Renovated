package com.tacz.guns.client.event;

import com.tacz.guns.block.GunDisplayCaseBlock;
import com.tacz.guns.block.GunDisplayCaseSlotHelper;
import com.tacz.guns.block.GunPegboardSlotHelper;
import com.tacz.guns.block.entity.DisplayRackBlockEntity;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.client.CustomBlockOutlineRenderer;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.ArrayList;
import java.util.List;

/**
 * 显示架描边：瞄准的格子标红、潜行时标出全部已占用格。
 *
 * <p>26.2 适配：Fabric 的 {@code LevelExtractionEvents.AFTER_BLOCK_OUTLINE_EXTRACTION} +
 * {@code RenderStateDataKey} + {@code LevelRenderEvents.BEFORE_BLOCK_OUTLINE} 两段式，
 * 改为 NeoForge 单事件 {@link ExtractBlockOutlineRenderStateEvent} + {@link CustomBlockOutlineRenderer}：
 * 目标判定在抽取阶段完成，几何提交由 NeoForge 在同一帧稍后回调，不需要跨阶段保存状态。</p>
 */
public final class DisplayRackHighlight {
    private record Cell(AABB box, int color) {}

    private static final class Material {
        static final RenderType LINES = create();

        private static RenderType create() {
            var pipeline = RenderPipeline.builder(RenderPipelines.LINES_SNIPPET)
                    .withLocation(Identifier.parse("tacz:pipeline/rack_cell_outline"))
                    .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
                    .withColorTargetState(ColorTargetState.DEFAULT).build();
            com.tacz.guns.compat.iris.IrisCompat.assignRackOutlinePipeline(pipeline);
            return RenderType.create("tacz_rack_cell_outline", RenderSetup.builder(pipeline).createRenderSetup());
        }
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(DisplayRackHighlight::onExtractOutline);
    }

    private static void onExtractOutline(ExtractBlockOutlineRenderStateEvent event) {
        if (!(event.getHitResult() instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = event.getBlockPos();
        var level = event.getLevel();
        if (!(level.getBlockEntity(pos) instanceof DisplayRackBlockEntity rack)) return;
        var state = rack.getBlockState();
        boolean cabinet = state.getBlock() instanceof GunDisplayCaseBlock;
        if (cabinet && state.getValue(GunDisplayCaseBlock.LOCKED)) return;
        var player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator()) return;
        int aimed = cabinet
                ? GunDisplayCaseSlotHelper.getSlot(state, pos, hit.getLocation())
                : GunPegboardSlotHelper.getSlot(state, pos, hit.getLocation());
        var cells = new ArrayList<Cell>();
        for (int i = 0; i < rack.slotCount(); ++i) {
            boolean occupied = !rack.getItem(i).isEmpty();
            if (player.isShiftKeyDown() ? !occupied : i != aimed) continue;
            var box = cabinet
                    ? GunDisplayCaseSlotHelper.getSlotAabb(state, BlockPos.ZERO, i)
                    : GunPegboardSlotHelper.getSlotAabb(state, BlockPos.ZERO, i);
            cells.add(new Cell(box, occupied ? 0xffff4444 : 0xffffff00));
        }
        if (cells.isEmpty()) return;
        // 立即快照，后续帧不读方块实体。
        List<Cell> snapshot = List.copyOf(cells);
        event.addCustomRenderer((renderState, collector, poseStack, levelRenderState) ->
                renderCells(snapshot, renderState, collector, poseStack, levelRenderState));
    }

    private static boolean renderCells(List<Cell> cells, BlockOutlineRenderState renderState,
                                       SubmitNodeCollector collector, PoseStack pose,
                                       LevelRenderState levelRenderState) {
        var pos = renderState.pos();
        var camera = levelRenderState.cameraRenderState.pos;
        pose.pushPose();
        pose.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
        // The picked rack is already visibility/range checked by vanilla's block pick.
        // Do not let a stored item's depth hide the edges of its own selected cell.
        var out = collector.order(1);
        for (var cell : cells) {
            out.submitShapeOutline(pose, Shapes.create(cell.box()), Material.LINES, cell.color(), 1f, false);
        }
        pose.popPose();
        return true;
    }

    private DisplayRackHighlight() {}
}
