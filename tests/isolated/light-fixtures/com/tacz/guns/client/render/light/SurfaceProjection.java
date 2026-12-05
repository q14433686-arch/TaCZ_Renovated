package com.tacz.guns.client.render.light;
import java.util.*; import com.mojang.blaze3d.vertex.*; import net.minecraft.client.multiplayer.ClientLevel; import net.minecraft.world.phys.*;
/** Deliberately simplified world/raycast fixture, not the production terrain projection. */
final class SurfaceProjection { static final int BLAST_RAYS=384,MUZZLE_RAYS=144; static int drawn;
 static BlockHitResult clip(ClientLevel w,Vec3 a,Vec3 b){return w.clip(a,b);} static Vec3 visibleOrigin(ClientLevel w,Vec3 a,Vec3 b){w.touch();return b;}
 static Vec3 airSide(ClientLevel w,Vec3 p){w.touch();return p;} static List<Patch> scatter(ClientLevel w,SpillField f,Vec3 c,int budget){w.touch();return List.of(new Patch());}
 record Patch(){void draw(PoseStack.Pose p,VertexConsumer v,Vec3 c,int rgb,float s,double bias){drawn++;}}
}
