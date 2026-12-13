package com.tacz.guns.client.event;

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
import java.util.List;

/**
 * 展示柜 / 挂板的格子高亮。
 *
 * <p>姊妹仓（Fabric）在 {@code LevelExtractionEvents.AFTER_BLOCK_OUTLINE_EXTRACTION} 里把格子
 * 写进渲染状态的 {@code RenderStateDataKey}，再在 {@code LevelRenderEvents.BEFORE_BLOCK_OUTLINE}
 * 里提交线条。26.2 没有这两个钩子的等价「数据键」API，因此这里退化成同一帧内：
 * 在 {@link SubmitCustomGeometryEvent} 时按当前准星命中重新计算格子并立即提交，
 * 仍然保证提交阶段不读方块实体（计算与提交都在同一客户端帧内完成，且命中结果取自
 * 原版已经做过的拣选）。</p>
 */
@EventBusSubscriber(modid = com.tacz.guns.GunMod.MOD_ID, value = Dist.CLIENT)
public final class DisplayRackHighlight {
    private DisplayRackHighlight() {
    }

    /** 由客户端初始化调用（幂等，保留寄存器语义）。 */
    public static void register() {
    }

    private record Cell(AABB box, int color) {
    }

    @SubscribeEvent
    public static void onSubmitGeometry(SubmitCustomGeometryEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.hitResult == null) {
            return;
        }
        if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        BlockPos pos = hit.getBlockPos();
        if (!(mc.level.getBlockEntity(pos) instanceof DisplayRackBlockEntity rack)) {
            return;
        }
        var state = rack.getBlockState();
        boolean cabinet = state.getBlock() instanceof GunDisplayCaseBlock;
        if (cabinet && state.getValue(GunDisplayCaseBlock.LOCKED)) {
            return;
        }
        var player = mc.player;
        if (player.isSpectator()) {
            return;
        }
        int aimed = cabinet
                ? GunDisplayCaseSlotHelper.getSlot(state, pos, hit.getLocation())
                : GunPegboardSlotHelper.getSlot(state, pos, hit.getLocation());
        List<Cell> cells = new ArrayList<>();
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
        var pose = event.getPoseStack();
        var camera = event.getLevelRenderState().cameraRenderState.pos;
        pose.pushPose();
        pose.translate(pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z);
        var out = event.getSubmitNodeCollector().order(1);
        for (var cell : cells) {
            out.submitShapeOutline(pose, Shapes.create(cell.box), RenderTypes.lines(), cell.color, 1f, false);
        }
        pose.popPose();
    }
}
