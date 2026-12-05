package net.minecraft.client.renderer.block.dispatch;
import java.util.*; import net.minecraft.core.Direction; import net.minecraft.client.resources.model.geometry.BakedQuad;
public class BlockStateModelPart { public final Map<Direction,List<BakedQuad>> sides=new HashMap<>(); public List<BakedQuad> getQuads(Direction d){return sides.getOrDefault(d,List.of());} }
