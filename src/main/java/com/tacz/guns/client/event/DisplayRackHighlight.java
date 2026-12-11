package com.tacz.guns.client.event;

import com.tacz.guns.GunMod;
import com.tacz.guns.block.GunDisplayCaseBlock;
import com.tacz.guns.block.GunDisplayCaseSlotHelper;
import com.tacz.guns.block.GunPegboardSlotHelper;
import com.tacz.guns.block.entity.DisplayRackBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

import java.util.ArrayList;

/**
 * Sister DisplayRackHighlight port: outline the aimed cell (red when occupied, yellow when
 * empty; all occupied cells while crouching), skipping locked display cases.
 *
 * <p>Adaptations from the Fabric split-phase design (LevelExtractionEvents +
 * LevelRenderEvents.BEFORE_BLOCK_OUTLINE + RenderStateDataKey): NeoForge fires a single
 * {@link SubmitCustomGeometryEvent} on the render thread, so the BE/hit-result reads happen
 * directly in the handler (same thread vanilla's block outline uses for those reads) and no
 * render-state key is needed. The custom ALWAYS_PASS pipeline
 * ({@code tacz:pipeline/rack_cell_outline} + sister IrisCompat hook) is simplified to the
 * vanilla {@link RenderTypes#lines()} - our {@code compat/iris/IrisCompat} carries no
 * {@code assignRackOutlinePipeline}, so cell edges use standard depth testing.</p>
 */
@EventBusSubscriber(modid = GunMod.MOD_ID, value = Dist.CLIENT)
public final class DisplayRackHighlight {
    private DisplayRackHighlight() {}

    private record Cell(AABB box, int color) {}

    @SubscribeEvent
    public static void onSubmitCustomGeometry(SubmitCustomGeometryEvent event) {
        var mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.isSpectator()) return;
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        var level = mc.level;
        if (level == null) return;
        var pos = hit.getBlockPos();
        if (!(level.getBlockEntity(pos) instanceof DisplayRackBlockEntity rack)) return;
        var state = rack.getBlockState();
        boolean cabinet = state.getBlock() instanceof GunDisplayCaseBlock;
        if (cabinet && state.getValue(GunDisplayCaseBlock.LOCKED)) return;
        var player = mc.player;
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
        // The picked rack is already visibility/range checked by vanilla's block pick.
        var pose = event.getPoseStack();
        var camera = mc.gameRenderer.getMainCamera().getPosition();
        pose.pushPose();
        pose.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
        var out = event.getSubmitNodeCollector().order(1);
        for (var cell : cells) {
            out.submitShapeOutline(pose, Shapes.create(cell.box), RenderTypes.lines(), cell.color, 1f, false);
        }
        pose.popPose();
    }
}
