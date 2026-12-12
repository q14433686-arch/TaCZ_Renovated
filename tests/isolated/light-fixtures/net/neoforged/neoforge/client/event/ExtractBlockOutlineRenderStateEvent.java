package net.neoforged.neoforge.client.event;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import java.util.*;
/** Callback signature mirrors the pinned NeoForge API, with no real event bus. */
public class ExtractBlockOutlineRenderStateEvent {
    @FunctionalInterface public interface Renderer {
        boolean render(BlockOutlineRenderState state, SubmitNodeCollector collector, PoseStack pose, LevelRenderState level);
    }
    private final ClientLevel level; private final BlockPos pos; private final BlockHitResult hit;
    public final List<Renderer> renderers = new ArrayList<>();
    public ExtractBlockOutlineRenderStateEvent(ClientLevel level,BlockPos pos,BlockHitResult hit){this.level=level;this.pos=pos;this.hit=hit;}
    public ClientLevel getLevel(){return level;} public BlockPos getBlockPos(){return pos;} public BlockHitResult getHitResult(){return hit;}
    public void addCustomRenderer(Renderer renderer){renderers.add(renderer);}
}
