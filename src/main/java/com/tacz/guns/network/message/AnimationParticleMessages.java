package com.tacz.guns.network.message;

import com.tacz.guns.GunMod;
import com.tacz.guns.network.ClientPacketBridge;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import com.tacz.guns.api.item.IGun;
import java.util.*;

/** Cosmetic event tokens only: no remote scripts, coordinates or particle parameters.
 * NeoForge 端口：Fabric PlayerLookup/ServerPlayNetworking → ServerLevel.players + connection.hasChannel + PacketDistributor。 */
public final class AnimationParticleMessages {
    private AnimationParticleMessages(){}
    public record Request(Identifier gun,String token) implements CustomPacketPayload {
        public static final Type<Request> TYPE=new Type<>(Identifier.fromNamespaceAndPath(GunMod.MOD_ID,"animation_particle_request"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Request> CODEC=StreamCodec.of(
            (b,p)->{b.writeIdentifier(p.gun);b.writeUtf(p.token,64);},b->new Request(b.readIdentifier(),b.readUtf(64)));
        public Request { if(!token.matches("[0-9a-f]{64}"))throw new IllegalArgumentException("Invalid particle token"); }
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
        public static void handle(Request message, IPayloadContext context){
            var player = context.player();
            context.enqueueWork(() -> { if (player instanceof ServerPlayer sender) relay(message, sender); });
        }
    }
    public record Delivery(int owner,Identifier gun,String token) implements CustomPacketPayload {
        public static final Type<Delivery> TYPE=new Type<>(Identifier.fromNamespaceAndPath(GunMod.MOD_ID,"animation_particle_delivery"));
        public static final StreamCodec<RegistryFriendlyByteBuf,Delivery> CODEC=StreamCodec.of(
            (b,p)->{b.writeVarInt(p.owner);b.writeIdentifier(p.gun);b.writeUtf(p.token,64);},
            b->new Delivery(b.readVarInt(),b.readIdentifier(),b.readUtf(64)));
        public Delivery { if(!token.matches("[0-9a-f]{64}"))throw new IllegalArgumentException("Invalid particle token"); }
        @Override public Type<? extends CustomPacketPayload> type(){return TYPE;}
        public static void handle(Delivery message, IPayloadContext context){
            context.enqueueWork(() -> ClientPacketBridge.invoke("onAnimationParticleDelivery",
                    new Class[]{Delivery.class}, message));
        }
    }
    private record Rate(long window,int count){}
    private static final Map<ServerPlayer,Rate> RATES=Collections.synchronizedMap(new WeakHashMap<>());
    public static void relay(Request request,ServerPlayer sender){
        var stack=sender.getMainHandItem();
        if(!sender.isAlive()||!(stack.getItem() instanceof IGun gun)||!gun.getGunId(stack).equals(request.gun))return;
        long tick=sender.level().getGameTime();var old=RATES.get(sender);
        if(old==null||tick<old.window||tick-old.window>=20)old=new Rate(tick,0);
        if(old.count>=64)return;RATES.put(sender,new Rate(old.window,old.count+1));
        var delivery=new Delivery(sender.getId(),request.gun,request.token);
        if (!(sender.level() instanceof ServerLevel level)) return;
        for(var target:level.players())if(target!=sender&&target.distanceToSqr(sender)<=128*128
                &&target.connection.hasChannel(Delivery.TYPE))PacketDistributor.sendToPlayer(target,delivery);
    }
}