package net.minecraft.client.renderer.item;
import java.util.*; import com.mojang.blaze3d.vertex.PoseStack; import net.minecraft.client.renderer.SubmitNodeCollector;
public class ItemStackRenderState { public static final List<Integer> LIGHTS=new ArrayList<>(); public void submit(PoseStack p,SubmitNodeCollector c,int light,int overlay,int outline){LIGHTS.add(light);} }
