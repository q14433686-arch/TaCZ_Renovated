package com.tacz.guns.client.event;

import com.tacz.guns.GunMod;
import com.tacz.guns.block.GunDisplayCaseBlock;
import com.tacz.guns.block.GunDisplayCaseSlotHelper;
import com.tacz.guns.block.GunPegboardSlotHelper;
import com.tacz.guns.block.entity.DisplayRackBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.2.0 展示架槽位高亮：对齐姊妹 {@code client/event/DisplayRackHighlight}（Fabric
 * WorldRenderEvents.AFTER_BLOCK_OUTLINE_EXTRACTION / BEFORE_BLOCK_OUTLINE + RenderStateDataKey）。
 *
 * <p>NeoForge 1.21.11 等价物：{@link ExtractBlockOutlineRenderStateEvent#addCustomRenderer}，由
 * {@code LevelRenderer} 的方块轮廓 pass 调用（{@code CustomBlockOutlineRenderer#render}）；返回 true
 * 抑制原版整块描边（同姊妹 BEFORE 回调 return true），改画 4×4 槽位格子框：准星对着的格子 → 有物品红
 * (0xffff4444) / 空位黄 (0xffffff00)；潜行 → 所有已占用格子（红）。上锁展示柜不画。
 */
@EventBusSubscriber(modid = GunMod.MOD_ID, value = Dist.CLIENT)
public final class DisplayRackHighlight {
    private DisplayRackHighlight() {
    }

    private record Cell(AABB box, int color) {
    }

    @SubscribeEvent
    public static void onExtractOutline(ExtractBlockOutlineRenderStateEvent event) {
        ClientLevel level = event.getLevel();
        BlockPos pos = event.getBlockPos();
        if (!(level.getBlockEntity(pos) instanceof DisplayRackBlockEntity rack)) {
            return;
        }
        var state = rack.getBlockState();
        boolean cabinet = state.getBlock() instanceof GunDisplayCaseBlock;
        if (cabinet && state.getValue(GunDisplayCaseBlock.LOCKED)) {
            return;
        }
        Player player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator()) {
            return;
        }
        int aimed = cabinet
                ? GunDisplayCaseSlotHelper.getSlot(state, pos, event.getHitResult().getLocation())
                : GunPegboardSlotHelper.getSlot(state, pos, event.getHitResult().getLocation());
        List<Cell> cells = new ArrayList<>();
        for (int i = 0; i < rack.slotCount(); ++i) {
            boolean occupied = !rack.getItem(i).isEmpty();
            if (player.isShiftKeyDown() ? !occupied : i != aimed) {
                continue;
            }
            AABB box = cabinet
                    ? GunDisplayCaseSlotHelper.getSlotAabb(state, BlockPos.ZERO, i)
                    : GunPegboardSlotHelper.getSlotAabb(state, BlockPos.ZERO, i);
            cells.add(new Cell(box, occupied ? 0xffff4444 : 0xffffff00));
        }
        if (cells.isEmpty()) {
            return;
        }
        List<Cell> snapshot = List.copyOf(cells);
        event.addCustomRenderer((outline, buffers, pose, highContrast, levelRenderState) -> {
            Vec3 camera = levelRenderState.cameraRenderState.pos;
            var vertices = buffers.getBuffer(RenderTypes.lines());
            for (Cell cell : snapshot) {
                ShapeRenderer.renderShape(pose, vertices, Shapes.create(cell.box()),
                        pos.getX() - camera.x, pos.getY() - camera.y, pos.getZ() - camera.z, cell.color(), 1f);
            }
            // 返回 true 会跳过原版 renderHitOutline 之后的 endLastBatch，这里自己收尾刷新本批线框。
            buffers.endLastBatch();
            return true;
        });
    }
}