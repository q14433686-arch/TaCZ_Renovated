package com.tacz.guns.client.event;

import com.tacz.guns.config.ClientConfig;
import com.tacz.guns.config.common.OtherConfig;
import com.tacz.guns.resource.GunPackLoader;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.*;
import net.minecraft.server.packs.PackType;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;

import java.util.*;

/**
 * 客户端独占「隐藏提示」偏好：远端服务器不能改本机 TOML，也不能替所有人关闭提示。
 *
 * <p>26.2 适配：Fabric {@code ClientPlayConnectionEvents} → NeoForge
 * {@link ClientPlayerNetworkEvent.LoggingIn}/{@link ClientPlayerNetworkEvent.LoggingOut}；
 * {@code ClientTickEvents.END_CLIENT_TICK} → {@link ClientTickEvent.Post}；
 * {@code ClientCommandRegistrationCallback} → {@link RegisterClientCommandsEvent}。</p>
 */
public final class PackCompatibilityNotice {
    private static final Set<String> pending = new LinkedHashSet<>();
    private static final Set<String> announced = new HashSet<>();
    private static int delay;

    private PackCompatibilityNotice() {}

    public static void accept(Collection<String> names) {
        for (String name : names) pending.add(name.replaceAll("[\\p{Cntrl}§]", ""));
    }

    public static Set<String> announcedPacks() {
        return Set.copyOf(announced);
    }

    public static void reset() {
        pending.clear();
        announced.clear();
        delay = 0;
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingIn event) -> {
            delay = 20;
            accept(GunPackLoader.INSTANCE.getPacksNeedingConversion(PackType.CLIENT_RESOURCES));
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> reset());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            Minecraft client = Minecraft.getInstance();
            if (client.player == null || (delay > 0 && --delay > 0)) return;
            if (OtherConfig.HIDE_GUN_PACK_COMPATIBILITY_WARNING.get()) return;
            var fresh = pending.stream().filter(n -> !announced.contains(n)).toList();
            if (fresh.isEmpty()) return;
            announced.addAll(fresh);
            var guide = Component.translatable("message.tacz.pack_compatibility.guide")
                    .withStyle(s -> s.withColor(ChatFormatting.GREEN).withUnderlined(true)
                            .withClickEvent(new ClickEvent.RunCommand("/tacz_pack_compat guide")));
            var dismiss = Component.translatable("message.tacz.pack_compatibility.dismiss")
                    .withStyle(s -> s.withColor(ChatFormatting.GRAY)
                            .withClickEvent(new ClickEvent.RunCommand("/tacz_pack_compat dismiss")));
            client.player.sendSystemMessage(Component.translatable("message.tacz.pack_compatibility.notice",
                            String.join(", ", fresh))
                    .withStyle(ChatFormatting.YELLOW).append(" ").append(guide).append(" ").append(dismiss));
        });
        NeoForge.EVENT_BUS.addListener(PackCompatibilityNotice::registerClientCommands);
    }

    private static void registerClientCommands(RegisterClientCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> root = LiteralArgumentBuilder.literal("tacz_pack_compat");
        root.then(LiteralArgumentBuilder.<CommandSourceStack>literal("guide").executes(ctx -> {
            ctx.getSource().sendSuccess(() -> Component.translatable("message.tacz.pack_compatibility.help"), false);
            return 1;
        }));
        root.then(LiteralArgumentBuilder.<CommandSourceStack>literal("dismiss").executes(ctx -> {
            OtherConfig.HIDE_GUN_PACK_COMPATIBILITY_WARNING.set(true);
            // 26.2：NeoForge 的 ModConfigSpec 直接提供 save()，无需 Fabric 那种自建 ConfigPersist。
            ClientConfig.spec.save();
            ctx.getSource().sendSuccess(() -> Component.translatable("message.tacz.pack_compatibility.hidden"), false);
            return 1;
        }));
        event.getDispatcher().register(root);
    }
}
