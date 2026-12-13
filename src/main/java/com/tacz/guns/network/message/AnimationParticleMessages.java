package com.tacz.guns.network.message;

import com.tacz.guns.network.ClientPacketBridge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import com.tacz.guns.api.item.IGun;
import java.util.*;

/** Cosmetic event tokens only: no remote scripts, coordinates or particle parameters. */
public final class AnimationParticleMessages {
    private AnimationParticleMessages(){}
    public record Request(Identifier gun,String token) implements CustomPacketPayload {
        public static final Type<Request> TYPE=new Type<>(Identifier.parse("tacz:animation_particle_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Request> CODEC=StreamCodec.of(
            (b,p)->{b.writeIdentifier(p.gun);b.writeUtf(p.token,64);},b->new Request(b.readIdentifier(),b.readUtf(64)));
        public Request { if(!token.matches("[0-9a-f]{64}"))throw new IllegalArgumentException("Invalid particle token"); }
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    public record Delivery(int owner,Identifier gun,String token) implements CustomPacketPayload {
        public static final Type<Delivery> TYPE=new Type<>(Identifier.parse("tacz:animation_particle_delivery"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Delivery> CODEC=StreamCodec.of(
            (b,p)->{b.writeVarInt(p.owner);b.writeIdentifier(p.gun);b.writeUtf(p.token,64);},
            b->new Delivery(b.readVarInt(),b.readIdentifier(),b.readUtf(64)));
        public Delivery { if(!token.matches("[0-9a-f]{64}"))throw new IllegalArgumentException("Invalid particle token"); }
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
    }
    private record Rate(long window,int count){}
    private static final Map<ServerPlayer,Rate> RATES=Collections.synchronizedMap(new WeakHashMap<>());
    /** C2S 入口：NeoForge registrar 的 IPayloadHandler 签名（姊妹线为 ServerPlayNetworking 回调）。 */
    public static void handleRequest(Request request, IPayloadContext context){
        context.enqueueWork(()->{
            if(context.player() instanceof ServerPlayer sender) relay(request,sender);
        });
    }

    /** S2C 入口：只做客户端主线程投递，语义同姊妹线 context.client().execute(...)。 */
    public static void handleDelivery(Delivery delivery, IPayloadContext context){
        context.enqueueWork(() -> ClientPacketBridge.invoke("onAnimationParticleDelivery",
                new Class[]{Delivery.class}, delivery));
    }

    public static void relay(Request request,ServerPlayer sender){
        var stack=sender.getMainHandItem();
        if(!sender.isAlive()||!(stack.getItem() instanceof IGun gun)||!gun.getGunId(stack).equals(request.gun))return;
        long tick=sender.level().getGameTime();var old=RATES.get(sender);
        if(old==null||tick<old.window||tick-old.window>=20)old=new Rate(tick,0);
        if(old.count>=64)return;RATES.put(sender,new Rate(old.window,old.count+1));
        var delivery=new Delivery(sender.getId(),request.gun,request.token);
        // 姊妹线：PlayerLookup.tracking(sender) 排除自己 + 128 格距离 + canSend 探测。
        // 本线：ChunkMap#getPlayersWatching（NeoForge 26.3 补丁公开，AttachmentSync 同款用法）等价
        // PlayerLookup.tracking；canSend 换成 ServerGamePacketListenerImpl#hasChannel。
        if(sender.level() instanceof net.minecraft.server.level.ServerLevel level){
            for(var target:level.getChunkSource().chunkMap.getPlayersWatching(sender)){
                if(target!=sender&&target.distanceToSqr(sender)<=128*128
                        &&target.connection.hasChannel(Delivery.TYPE))PacketDistributor.sendToPlayer(target,delivery);
            }
        }
    }
}
