package com.tacz.guns.client.render.light;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.block.GunDisplayCaseBlock;
import com.tacz.guns.block.GunDisplayCaseSlotHelper;
import com.tacz.guns.block.GunPegboardSlotHelper;
import com.tacz.guns.block.entity.DisplayRackBlockEntity;
import com.tacz.guns.client.event.DisplayRackHighlight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.BlockOutlineRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ExtractBlockOutlineRenderStateEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Production extraction and renderer callbacks over isolated events/world/collector, not NeoForge itself. */
class DisplayRackHighlightContractTest {
    private final Minecraft mc = Minecraft.getInstance();
    private ClientLevel world;

    @BeforeEach void setup() {
        world = new ClientLevel(); mc.level = world; mc.player = new Player();
        GunDisplayCaseSlotHelper.aimed = GunPegboardSlotHelper.aimed = -1;
    }

    private DisplayRackBlockEntity rack(BlockPos pos, boolean cabinet, boolean... occupied) {
        var rack = new DisplayRackBlockEntity();
        if (cabinet) rack.state.block = new GunDisplayCaseBlock();
        for (boolean value : occupied) {
            var stack = new ItemStack(new Item()); stack.empty = !value; rack.items.add(stack);
        }
        world.blockEntities.put(pos, rack);
        return rack;
    }

    private ExtractBlockOutlineRenderStateEvent event(BlockPos pos) {
        return new ExtractBlockOutlineRenderStateEvent(world, pos,
                new BlockHitResult(HitResult.Type.BLOCK, pos, Direction.UP, Vec3.ZERO));
    }

    private boolean render(ExtractBlockOutlineRenderStateEvent event, BlockPos pos, Vec3 camera, SubmitNodeCollector out) {
        var level = new LevelRenderState(); level.cameraRenderState.pos = camera;
        return event.renderers.get(0).render(new BlockOutlineRenderState(pos), out, new PoseStack(), level);
    }

    @Test void interleavedWorldExtractionsKeepTheirOwnCellsAndPositions() {
        var firstPos = new BlockPos(10, 20, 30); var secondPos = new BlockPos(40, 50, 60);
        var first = rack(firstPos, true, false, true);
        var second = rack(secondPos, false, false, true);
        GunDisplayCaseSlotHelper.aimed = 0; GunPegboardSlotHelper.aimed = 1;
        var firstEvent = event(firstPos); DisplayRackHighlight.onExtractBlockOutline(firstEvent);
        // Later mutation/extraction must not replace the first callback's list.
        first.items.get(0).empty = false;
        var secondEvent = event(secondPos); DisplayRackHighlight.onExtractBlockOutline(secondEvent);
        second.items.get(1).empty = true;
        world.forbidReads = true;
        var firstOut = new SubmitNodeCollector(); var secondOut = new SubmitNodeCollector();
        assertFalse(render(firstEvent, firstPos, new Vec3(1,2,3), firstOut));
        assertFalse(render(secondEvent, secondPos, new Vec3(4,5,6), secondOut));
        assertEquals(1, firstOut.outlines.size()); assertEquals(1, secondOut.outlines.size());
        var a = firstOut.outlines.get(0); var b = secondOut.outlines.get(0);
        assertEquals(0, a.box().slot); assertEquals(0xffffff00, a.color());
        assertEquals(1, b.box().slot); assertEquals(0xffff4444, b.color());
        assertArrayEquals(new double[]{9,18,27}, new double[]{a.x(),a.y(),a.z()}, 1e-9);
        assertArrayEquals(new double[]{36,45,54}, new double[]{b.x(),b.y(),b.z()}, 1e-9);
        assertEquals(1, a.order()); assertEquals(1f, a.width()); assertFalse(a.cull());
    }

    @Test void shiftSnapshotContainsOnlyOccupiedSlotsAtExtractionTime() {
        var pos = new BlockPos(0,0,0); var rack = rack(pos, true, true, false, true);
        mc.player.shift = true; var event = event(pos); DisplayRackHighlight.onExtractBlockOutline(event);
        rack.items.get(0).empty = true; rack.items.get(1).empty = false;
        world.forbidReads = true;
        var out = new SubmitNodeCollector(); assertFalse(render(event, pos, Vec3.ZERO, out));
        assertEquals(2, out.outlines.size());
        assertEquals(0, out.outlines.get(0).box().slot); assertEquals(2, out.outlines.get(1).box().slot);
        assertTrue(out.outlines.stream().allMatch(x -> x.color() == 0xffff4444));
    }

    @Test void noHitNoRackOrNoSelectedCellsRegistersNothing() {
        var pos = new BlockPos(0,0,0);
        var noHit = new ExtractBlockOutlineRenderStateEvent(world, pos, null);
        DisplayRackHighlight.onExtractBlockOutline(noHit); assertTrue(noHit.renderers.isEmpty());
        var miss = new ExtractBlockOutlineRenderStateEvent(world,pos,
                new BlockHitResult(HitResult.Type.MISS,pos,Direction.UP,Vec3.ZERO));
        DisplayRackHighlight.onExtractBlockOutline(miss); assertTrue(miss.renderers.isEmpty());
        var noRack = event(pos); DisplayRackHighlight.onExtractBlockOutline(noRack); assertTrue(noRack.renderers.isEmpty());
        rack(pos, false, false); var noSlot = event(pos); DisplayRackHighlight.onExtractBlockOutline(noSlot);
        assertTrue(noSlot.renderers.isEmpty());
    }

    @Test void lockedCabinetAndSpectatorsRegisterNothing() {
        var pos = new BlockPos(0,0,0); var rack = rack(pos, true, true);
        GunDisplayCaseSlotHelper.aimed = 0; rack.state.locked = true;
        var locked = event(pos); DisplayRackHighlight.onExtractBlockOutline(locked); assertTrue(locked.renderers.isEmpty());
        rack.state.locked = false; mc.player.spectator = true;
        var spectator = event(pos); DisplayRackHighlight.onExtractBlockOutline(spectator); assertTrue(spectator.renderers.isEmpty());
        mc.player = null; var absent = event(pos); DisplayRackHighlight.onExtractBlockOutline(absent); assertTrue(absent.renderers.isEmpty());
    }
}
