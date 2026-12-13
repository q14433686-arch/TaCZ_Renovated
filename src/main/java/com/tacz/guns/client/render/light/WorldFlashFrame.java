package com.tacz.guns.client.render.light;

import com.tacz.guns.GunMod;
import com.tacz.guns.client.render.scope.ScopePipRenderer;
import com.tacz.guns.client.renderer.block.DisplayRackRenderer;
import com.tacz.guns.compat.iris.IrisCompat;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** Extract the world-dependent flash data once; only the resulting snapshot is used by submit.
 * Never intercept global light queries (inventory, hands, chunk cache or the light engine). */
@EventBusSubscriber(modid = GunMod.MOD_ID, value = Dist.CLIENT)
public final class WorldFlashFrame {
    record Source(SpillField field, float strength, int rgb) {}
    private static final ContextKey<WorldFlashFrame> FRAME =
            new ContextKey<>(Identifier.fromNamespaceAndPath(GunMod.MOD_ID, "world_flash_frame"));
    private static final ScopedValue<Submission> ACTIVE = ScopedValue.newInstance();

    private static final class LightChange {
        private final IntSupplier get;
        private final IntConsumer set;
        private final int block;
        private int before, applied;
        private boolean active;
        LightChange(IntSupplier get, IntConsumer set, int block) { this.get = get; this.set = set; this.block = block; }
        void apply() {
            if (active) return;
            before = get.getAsInt();
            applied = raiseBlockLight(before, block);
            if (before != applied) { set.accept(applied); active = true; }
        }
        void restore() {
            if (!active) return;
            active = false;
            int current = get.getAsInt();
            // raiseBlockLight replaces the low 16 bits. Restore those exact original bits
            // only if they are still ours; retain changes to the upper or block half
            // made by another renderer while this scope was active.
            if ((current & 0xffff) == (applied & 0xffff)) {
                set.accept((current & 0xffff0000) | (before & 0xffff));
            }
        }
    }
    private static final class Submission {
        final WorldFlashFrame frame;
        final @Nullable Submission parent;
        final List<LightChange> changes = new ArrayList<>();
        Submission(WorldFlashFrame frame, @Nullable Submission parent) { this.frame = frame; this.parent = parent; }
        void restore() { for (int i = changes.size()-1; i >= 0; --i) changes.get(i).restore(); }
        void reapply() { for (var change : changes) change.apply(); }
    }

    final List<SurfaceLights.Draw> draws;
    private final long generation, epoch;
    private final Map<EntityRenderState, Integer> entities;
    private final Map<BlockEntityRenderState, Integer> blockEntities;
    private final Map<DisplayRackRenderer.State, DisplayRackRenderer.Flash> racks;

    private WorldFlashFrame(List<SurfaceLights.Draw> draws, long generation, long epoch,
                            Map<EntityRenderState, Integer> entities, Map<BlockEntityRenderState, Integer> blockEntities,
                            Map<DisplayRackRenderer.State, DisplayRackRenderer.Flash> racks) {
        this.draws = List.copyOf(draws);
        this.generation = generation;
        this.epoch = epoch;
        this.entities = Collections.unmodifiableMap(new IdentityHashMap<>(entities));
        this.blockEntities = Collections.unmodifiableMap(new IdentityHashMap<>(blockEntities));
        this.racks = Collections.unmodifiableMap(new IdentityHashMap<>(racks));
    }

    @SubscribeEvent
    public static void extract(ExtractLevelRenderStateEvent event) {
        var state = event.getRenderState();
        // Also clear explicitly if an extraction has no pulse or belongs to another level.
        state.setRenderData(FRAME, null);
        var sampler = SurfaceLights.prepare(event.getLevel(), state.cameraRenderState);
        if (sampler != null) {
            var frame = capture(state, sampler);
            if (frame.isCurrent()) state.setRenderData(FRAME, frame);
        }
    }

    static WorldFlashFrame capture(LevelRenderState state, Sampler sampler) {
        var entities = new IdentityHashMap<EntityRenderState, Integer>();
        var blocks = new IdentityHashMap<BlockEntityRenderState, Integer>();
        var racks = new IdentityHashMap<DisplayRackRenderer.State, DisplayRackRenderer.Flash>();
        // Match the old submit order: all entities, then non-rack block entities, then
        // each rack's surface and slots in block-entity order. The ray budgets are shared.
        for (var e : state.entityRenderStates) {
            int lit = sampler.light(e.lightCoords, e.x, e.y + .55 * e.boundingBoxHeight, e.z, null, null);
            if (lit != e.lightCoords) entities.put(e, LightCoordsUtil.block(lit));
        }
        for (var b : state.blockEntityRenderStates) {
            if (b instanceof DisplayRackRenderer.State) continue;
            var pos = b.blockPos;
            int lit = sampler.light(b.lightCoords, pos.getX()+.5, pos.getY()+.5, pos.getZ()+.5, pos, null);
            if (lit != b.lightCoords) blocks.put(b, LightCoordsUtil.block(lit));
        }
        for (var b : state.blockEntityRenderStates) {
            if (b instanceof DisplayRackRenderer.State rack) {
                racks.put(rack, DisplayRackRenderer.extractFlash(rack, sampler, state.cameraRenderState.pos));
            }
        }
        return new WorldFlashFrame(sampler.draws, sampler.generation, sampler.epoch, entities, blocks, racks);
    }

    /** Generation and session identity only; no world data is consulted at submit time. */
    public boolean isCurrent() { return SurfaceLights.isCurrent(generation, epoch); }
    private static @Nullable Submission active() { return ACTIVE.isBound() ? ACTIVE.get() : null; }
    public static @Nullable WorldFlashFrame current() {
        var active = active();
        if (active == null) return null;
        if (!active.frame.isCurrent()) { invalidateActiveSubmission(); return null; }
        return active.frame;
    }
    /** Restore receiver overrides on this submission thread as soon as a frame is invalidated.
     * Already-queued ordinary entity nodes cannot be retracted by this mechanism. */
    static void invalidateActiveSubmission() {
        for (var submission = active(); submission != null; submission = submission.parent) submission.restore();
    }
    public @Nullable DisplayRackRenderer.Flash rack(DisplayRackRenderer.State state) { return racks.get(state); }

    /** Keep an independently extracted light floor without lowering another mod's later light
     * or overwriting its sky column. */
    public static int raiseBlockLight(int ambient, int block) {
        if (block <= LightCoordsUtil.block(ambient)) return ambient;
        // Minecraft's withBlock masks away the top byte too; the temporary override owns
        // only the low half, so preserve all upper bits for other render-state users.
        return (ambient & 0xffff0000) | (LightCoordsUtil.withBlock(ambient, block) & 0xffff);
    }

    public static void submitWorld(LevelRenderState state, Runnable original) {
        // PIP may reuse this exact LevelRenderState before the main pass; Iris shadow
        // replays must not inherit the active main-world scope either.
        var extracted = ScopePipRenderer.isInsideScopeLevelRender() || IrisCompat.isRenderShadow()
                ? null : state.getRenderData(FRAME);
        var frame = extracted != null && extracted.isCurrent() ? extracted : null;
        var parent = active();
        if (frame == null) {
            if (parent == null) { original.run(); return; }
            // A nested excluded pass can reuse the very same mutable receiver states.
            // Temporarily suspend every enclosing override, not just the scope marker.
            var suspended = new ArrayList<Submission>();
            for (var s = parent; s != null; s = s.parent) { s.restore(); suspended.add(s); }
            try { ScopedValue.where(ACTIVE, null).run(original); }
            finally {
                for (int i = suspended.size()-1; i >= 0; --i) {
                    var s = suspended.get(i);
                    if (s.frame.isCurrent()) s.reapply();
                }
            }
            return;
        }
        var submission = new Submission(frame, parent);
        ScopedValue.where(ACTIVE, submission).run(() -> {
            try {
                frame.applyLights(state, submission.changes);
                original.run();
            } finally { submission.restore(); }
        });
    }

    private void applyLights(LevelRenderState state, List<LightChange> changes) {
        // Only touch states still being submitted in this pass. PIP can consume the lists
        // and preserve its nodes rather than submit the entities again in the main pass.
        for (var e : state.entityRenderStates) {
            var block = entities.get(e);
            if (block == null) continue;
            var change = new LightChange(() -> e.lightCoords, value -> e.lightCoords = value, block);
            changes.add(change);
            change.apply();
        }
        for (var b : state.blockEntityRenderStates) {
            var block = blockEntities.get(b);
            if (block == null) continue;
            var change = new LightChange(() -> b.lightCoords, value -> b.lightCoords = value, block);
            changes.add(change);
            change.apply();
        }
    }

    /** Mutable and world-bearing only while the extraction event is running. */
    public static final class Sampler {
        final ClientLevel level;
        final List<Source> sources;
        final List<SurfaceLights.Draw> draws;
        final long generation, epoch;
        private int objectRays = 96, rackRays = 96, racks = 16;

        Sampler(ClientLevel level, List<Source> sources, List<SurfaceLights.Draw> draws, long generation, long epoch) {
            this.level = level;
            this.sources = List.copyOf(sources);
            this.draws = List.copyOf(draws);
            this.generation = generation;
            this.epoch = epoch;
        }

        /** Only raise the block column; existing higher light, sky and fullbright win. */
        int light(int ambient, double x, double y, double z, @Nullable BlockPos self, @Nullable Direction face) {
            int best = LightCoordsUtil.block(ambient), original = best;
            for (var s : sources) {
                if (best == 15 || objectRays == 0) break;
                float gain = s.field.gain(x,y,z) * s.strength;
                int value = Math.round(15 * (float)Math.sqrt(gain));
                if (value <= best || !facing(s, x,y,z, face)) continue;
                objectRays--;
                if (visible(s, new Vec3(x,y,z), self, face)) best = value;
            }
            return best == original ? ambient : LightCoordsUtil.withBlock(ambient, best);
        }

        public int rackSlotLight(int ambient, BlockPos pos, Direction facing) {
            var p = Vec3.atCenterOf(pos).relative(facing, -.25);
            return light(ambient, p.x,p.y,p.z, pos, facing);
        }
        boolean admitRack(BlockPos pos) {
            if (racks == 0 || rackRays == 0) return false;
            for (var s : sources) {
                double range = s.field.boundingRadius()+1;
                if (s.field.boundingCenter().distanceToSqr(Vec3.atCenterOf(pos)) < range*range) { racks--; return true; }
            }
            return false;
        }
        int reflectedColor(Vec3 p, Direction normal, BlockPos self, float ambient) {
            float best = 0;
            int rgb = 0;
            for (var s : sources) {
                float gain = s.field.gain(p.x,p.y,p.z) * s.strength * ambient;
                if (gain <= Math.max(.006f,best) || !facing(s, p.x,p.y,p.z, normal) || rackRays == 0) continue;
                rackRays--;
                if (visible(s, p.relative(normal,.012), self, normal)) { best = gain; rgb = s.rgb; }
            }
            // Modulate the actual rack atlas texels in display space, as before.
            float diffuse = (float)Math.sqrt(best);
            return Math.round((rgb>>16 & 255)*diffuse)<<16 | Math.round((rgb>>8 & 255)*diffuse)<<8 | Math.round((rgb & 255)*diffuse);
        }
        private static boolean facing(Source s,double x,double y,double z,@Nullable Direction face) {
            if (face == null) return true;
            var o = s.field.source();
            return (o.x-x)*face.getStepX() + (o.y-y)*face.getStepY() + (o.z-z)*face.getStepZ() > 0;
        }
        private boolean visible(Source s, Vec3 target, @Nullable BlockPos self, @Nullable Direction face) {
            var hit = SurfaceProjection.clip(level, s.field.source(), target);
            // A different block is always a blocker; a rack's opposite wall is too.
            return hit.getType() == HitResult.Type.MISS || self != null && self.equals(hit.getBlockPos()) && (face == null || hit.getDirection()==face);
        }
    }
}
