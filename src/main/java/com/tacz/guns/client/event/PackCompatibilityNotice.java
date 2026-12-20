package com.tacz.guns.client.event;

import com.tacz.guns.GunMod;
import com.tacz.guns.config.CommonConfig;
import com.tacz.guns.config.common.OtherConfig;
import com.tacz.guns.resource.GunPackLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Client-owned hide preference: a remote server cannot change local TOML or dismiss for everyone.
 * <p>
 * 1.2.0 姊妹线用 Fabric 的 {@code ClientPlayConnectionEvents} / {@code ClientTickEvents} /
 * {@code ClientCommandRegistrationCallback}；本线换成 NeoForge 的游戏总线事件
 * （{@code ClientPlayerNetworkEvent} / {@code ClientTickEvent.Post} / {@code RegisterClientCommandsEvent}）。
 */
@EventBusSubscriber(modid = GunMod.MOD_ID, value = Dist.CLIENT)
public final class PackCompatibilityNotice {
    private static final Set<String> pending = new LinkedHashSet<>(), announced = new HashSet<>();
    private static int delay;

    private PackCompatibilityNotice() {
    }

    public static void accept(Collection<String> names) {
        for (String name : names) {
            pending.add(name.replaceAll("[\\p{Cntrl}§]", ""));
        }
    }

    public static Set<String> announcedPacks() {
        return Set.copyOf(announced);
    }

    public static void reset() {
        pending.clear();
        announced.clear();
        delay = 0;
    }

    @SubscribeEvent
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        delay = 20;
        accept(GunPackLoader.INSTANCE.getPacksNeedingConversion(PackType.CLIENT_RESOURCES));
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        reset();
    }

    @SubscribeEvent
    public static void onClientTickPost(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || (delay > 0 && --delay > 0)) {
            return;
        }
        if (OtherConfig.HIDE_GUN_PACK_COMPATIBILITY_WARNING.get()) {
            return;
        }
        var fresh = pending.stream().filter(n -> !announced.contains(n)).toList();
        if (fresh.isEmpty()) {
            return;
        }
        announced.addAll(fresh);
        var guide = Component.translatable("message.tacz.pack_compatibility.guide").withStyle(s -> s.withColor(ChatFormatting.GREEN).withUnderlined(true)
                .withClickEvent(new ClickEvent.RunCommand("/tacz_pack_compat guide")));
        var dismiss = Component.translatable("message.tacz.pack_compatibility.dismiss").withStyle(s -> s.withColor(ChatFormatting.GRAY)
                .withClickEvent(new ClickEvent.RunCommand("/tacz_pack_compat dismiss")));
        client.player.displayClientMessage(Component.translatable("message.tacz.pack_compatibility.notice", String.join(", ", fresh))
                .withStyle(ChatFormatting.YELLOW).append(" ").append(guide).append(" ").append(dismiss), false);
    }

    @SubscribeEvent
    public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("tacz_pack_compat")
                .then(Commands.literal("guide").executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.translatable("message.tacz.pack_compatibility.help"), false);
                    return 1;
                }))
                .then(Commands.literal("dismiss").executes(ctx -> {
                    OtherConfig.HIDE_GUN_PACK_COMPATIBILITY_WARNING.set(true);
                    // 姊妹线用 ConfigPersist.saveAll()；本线直接存 CommonConfig（tacz-common.toml）。
                    CommonConfig.spec.save();
                    ctx.getSource().sendSuccess(() -> Component.translatable("message.tacz.pack_compatibility.hidden"), false);
                    return 1;
                })));
    }
}
