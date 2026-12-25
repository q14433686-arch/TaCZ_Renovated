package com.tacz.guns.client.event;

import com.tacz.guns.block.entity.DisplayRackBlockEntity;
import com.tacz.guns.block.GunPegboardSlotHelper;
import com.tacz.guns.block.GunDisplayCaseSlotHelper;
import com.tacz.guns.block.GunDisplayCaseBlock;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPassLayouts;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.tacz.guns.compat.iris.IrisCompat;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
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
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * 展示柜 / 挂板的「选中格」描边：准星对着的格子（或按住潜行时全部已占用格）画线框。
 *
 * <p>姊妹线用 Fabric 的 {@code LevelExtractionEvents.AFTER_BLOCK_OUTLINE_EXTRACTION} 把格子
 * 列表挂到描边渲染状态上，再用 {@code LevelRenderEvents.BEFORE_BLOCK_OUTLINE} 提交。
 * NeoForge 的对应物是 {@link ExtractBlockOutlineRenderStateEvent} +
 * {@code CustomBlockOutlineRenderer}：提取阶段算好格子（只读方块实体的不可变快照），
 * 渲染阶段用事件给的 collector 提交；返回 {@code false} 表示<b>不</b>吞掉原版方块描边
 * （与姊妹线恒返回 true 的语义一致）。每个回调只捕获其自身的不可变格子快照：
 * 即使另一次世界提取先发生，也不会覆盖尚未提交的描边。
 */
public final class DisplayRackHighlight {
    private record Cell(AABB box, int color) {}

    // 26.4 管线定义（与姊妹线一致）：单一管线，既供 RegisterRenderPipelinesEvent 登记，也供 RenderType 使用。
    private static final RenderPipeline RACK_OUTLINE_PIPELINE = RenderPipeline.builder(RenderPipelines.MATRICES_FOG_SNIPPET)
            .withCull(false).withVertexShader("core/rendertype_lines").withFragmentShader("core/rendertype_lines")
            .withVertexBinding(0, com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)
            .withPrimitiveTopology(com.mojang.renderpearl.api.pipeline.PrimitiveTopology.LINES)
            .withLocation(Identifier.parse("tacz:pipeline/rack_cell_outline"))
            .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false))
            .withColorTargetState(ColorTargetState.DEFAULT).build();

    private static class Material {
        static final RenderType LINES = create();

        private static RenderType create() {
            IrisCompat.assignRackOutlinePipeline(RACK_OUTLINE_PIPELINE);
            return RenderType.create("tacz_rack_cell_outline", RenderSetup.nonOitBuilder(RACK_OUTLINE_PIPELINE).createRenderSetup());
        }
    }

    /** 本仓所有自定义管线一律在 RegisterRenderPipelinesEvent 登记。 */
    public static void registerPipeline(RegisterRenderPipelinesEvent event) {
        event.registerStaticPipeline(RACK_OUTLINE_PIPELINE, RenderPassLayouts.COLOR_DEPTH);
    }

    /** 提取阶段：只读方块实体，不在提交期读可变状态。 */
    public static void onExtractBlockOutline(ExtractBlockOutlineRenderStateEvent event) {
        BlockHitResult hit = event.getHitResult();
        if (hit == null || hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        BlockPos pos = event.getBlockPos();
        if (!(event.getLevel().getBlockEntity(pos) instanceof DisplayRackBlockEntity rack)) {
            return;
        }
        var state = rack.getBlockState();
        boolean cabinet = state.getBlock() instanceof GunDisplayCaseBlock;
        if (cabinet && state.getValue(GunDisplayCaseBlock.LOCKED)) {
            return;
        }
        var player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator()) {
            return;
        }
        int aimed = cabinet
                ? GunDisplayCaseSlotHelper.getSlot(state, pos, hit.getLocation())
                : GunPegboardSlotHelper.getSlot(state, pos, hit.getLocation());
        var cells = new ArrayList<Cell>();
        for (int i = 0; i < rack.slotCount(); ++i) {
            boolean occupied = !rack.getItem(i).isEmpty();
            if (player.isShiftKeyDown() ? !occupied : i != aimed) {
                continue;
            }
            var box = cabinet
                    ? GunDisplayCaseSlotHelper.getSlotAabb(state, BlockPos.ZERO, i)
                    : GunPegboardSlotHelper.getSlotAabb(state, BlockPos.ZERO, i);
            cells.add(new Cell(box, occupied ? 0xffff4444 : 0xffffff00));
        }
        if (cells.isEmpty()) {
            return;
        }
        List<Cell> snapshot = List.copyOf(cells);
        event.addCustomRenderer((renderState, collector, pose, levelRenderState) ->
                render(snapshot, renderState, collector, pose, levelRenderState));
    }

    private static boolean render(List<Cell> cells, BlockOutlineRenderState renderState,
                                  SubmitNodeCollector collector, PoseStack pose, LevelRenderState levelRenderState) {
        if (!cells.isEmpty()) {
            var camera = levelRenderState.cameraRenderState.pos;
            var pos = renderState.pos();
            pose.pushPose();
            pose.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
            // The picked rack is already visibility/range checked by vanilla's block pick.
            // Do not let a stored item's depth hide the edges of its own selected cell.
            var out = collector.order(1);
            for (var cell : cells) {
                out.submitShapeOutline(pose, Shapes.create(cell.box), Material.LINES, cell.color, 1f, false);
            }
            pose.popPose();
        }
        return false;
    }

    private DisplayRackHighlight() {
    }
}
