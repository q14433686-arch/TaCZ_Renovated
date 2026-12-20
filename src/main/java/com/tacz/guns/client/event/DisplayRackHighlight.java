package com.tacz.guns.client.event;

import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.tacz.guns.block.GunDisplayCaseBlock;
import com.tacz.guns.block.GunDisplayCaseSlotHelper;
import com.tacz.guns.block.GunPegboardSlotHelper;
import com.tacz.guns.block.entity.DisplayRackBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;

import java.util.ArrayList;
import java.util.List;

/** Extract the targeted cell (or all occupied cells when crouching); don't read the BE during submission. */
public final class DisplayRackHighlight {
    private record Cell(AABB box, int color) {}

    private static class Material {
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

    /** NeoForge 等价于姊妹线的 AFTER_BLOCK_OUTLINE_EXTRACTION + BEFORE_BLOCK_OUTLINE 两段：
     *  同一个事件里先提取高亮格子，再登记一个 {@code CustomBlockOutlineRenderer} 在描边提交时画出来。 */
    public static void onExtractBlockOutline(ExtractBlockOutlineRenderStateEvent event) {
        var pos = event.getBlockPos();
        var state = event.getBlockState();
        if (!(event.getLevel().getBlockEntity(pos) instanceof DisplayRackBlockEntity rack)) return;
        boolean cabinet = state.getBlock() instanceof GunDisplayCaseBlock;
        if (cabinet && state.getValue(GunDisplayCaseBlock.LOCKED)) return;
        var player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator()) return;
        var hit = event.getHitResult();
        if (hit == null || hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) return;
        int aimed = cabinet ? GunDisplayCaseSlotHelper.getSlot(state, pos, hit.getLocation()) : GunPegboardSlotHelper.getSlot(state, pos, hit.getLocation());
        var cells = new ArrayList<Cell>();
        for (int i = 0; i < rack.slotCount(); ++i) {
            boolean occupied = !rack.getItem(i).isEmpty();
            if (player.isShiftKeyDown() ? !occupied : i != aimed) continue;
            var box = cabinet ? GunDisplayCaseSlotHelper.getSlotAabb(state, net.minecraft.core.BlockPos.ZERO, i)
                    : GunPegboardSlotHelper.getSlotAabb(state, net.minecraft.core.BlockPos.ZERO, i);
            cells.add(new Cell(box, occupied ? 0xffff4444 : 0xffffff00));
        }
        if (cells.isEmpty()) return;
        List<Cell> snapshot = List.copyOf(cells);
        event.addCustomRenderer((renderState, submitNodeCollector, poseStack, levelRenderState) -> {
            var camera = levelRenderState.cameraRenderState.pos;
            poseStack.pushPose();
            poseStack.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
            // The picked rack is already visibility/range checked by vanilla's block pick.
            // Do not let a stored item's depth hide the edges of its own selected cell.
            var out = submitNodeCollector.order(1);
            for (var cell : snapshot) out.submitShapeOutline(poseStack, Shapes.create(cell.box), Material.LINES, cell.color, 1f, false);
            poseStack.popPose();
            // 高亮格已画完：抑制原版整块描边（与姊妹线 BEFORE_BLOCK_OUTLINE 返回 true 一致）。
            return true;
        });
    }
}