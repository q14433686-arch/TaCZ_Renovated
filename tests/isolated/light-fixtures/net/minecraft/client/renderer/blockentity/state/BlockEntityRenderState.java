package net.minecraft.client.renderer.blockentity.state;
import net.minecraft.core.BlockPos; import com.tacz.guns.block.entity.DisplayRackBlockEntity; import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
public class BlockEntityRenderState { public BlockPos blockPos; public int lightCoords;
 public static void extractBase(DisplayRackBlockEntity r,BlockEntityRenderState s,ModelFeatureRenderer.CrumblingOverlay o){s.blockPos=r.getBlockPos();s.lightCoords=r.light;}
}
