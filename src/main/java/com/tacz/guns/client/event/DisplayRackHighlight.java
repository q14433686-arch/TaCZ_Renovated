package com.tacz.guns.client.event;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.tacz.guns.block.GunDisplayCaseBlock;
import com.tacz.guns.block.GunDisplayCaseSlotHelper;
import com.tacz.guns.block.GunPegboardSlotHelper;
import com.tacz.guns.block.entity.DisplayRackBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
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
            RenderPipeline pipeline = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.LINES_SNIPPET)
                    .withLocation(Identifier.parse("tacz:pipeline/rack_cell_outline"))
                    .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST).withDepthWrite(false).withoutBlend().build());
            com.tacz.guns.compat.iris.IrisCompat.assignPipelineToIris(pipeline, "LINES", "rack_cell_outline");
            return RenderType.create("tacz_rack_cell_outline", RenderSetup.builder(pipeline).createRenderSetup());
        }
    }

    /** NeoForge 26.1.2: one event extracts cells and registers a CustomBlockOutlineRenderer. */
    public static void onExtractBlockOutline(ExtractBlockOutlineRenderStateEvent event) {
        var pos = event.getBlockPos();
        var state = event.getBlockState();
        if (!(event.getLevel().getBlockEntity(pos) instanceof DisplayRackBlockEntity rack)) return;
        boolean cabinet = state.getBlock() instanceof GunDisplayCaseBlock;
        if (cabinet && state.getValue(GunDisplayCaseBlock.LOCKED)) return;
        var player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator()) return;
        var hit = event.getHitResult();
        if (hit == null || hit.getType() != HitResult.Type.BLOCK) return;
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
        event.addCustomRenderer((renderState, buffer, poseStack, translucentPass, levelRenderState) -> {
            var camera = levelRenderState.cameraRenderState.pos;
            var outlinePos = renderState.pos();
            var vertices = buffer.getBuffer(Material.LINES);
            for (var cell : snapshot) {
                ShapeRenderer.renderShape(poseStack, vertices, Shapes.create(cell.box),
                        outlinePos.getX() - camera.x, outlinePos.getY() - camera.y, outlinePos.getZ() - camera.z,
                        cell.color, 1f);
            }
            return true;
        });
    }
}
