package com.tacz.guns.client.event;

import com.tacz.guns.GunMod;
import com.tacz.guns.config.ConfigPersist;
import com.tacz.guns.config.common.OtherConfig;
import com.tacz.guns.resource.GunPackLoader;
import net.minecraft.ChatFormatting;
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
 * 客户端自有的「枪包需要转换」提示。
 *
 * <p>姊妹仓用 {@code ClientPlayConnectionEvents}/{@code ClientTickEvents}/{@code ClientCommandRegistrationCallback}
 * 三个 Fabric 钩子；26.2 对应 {@link ClientPlayerNetworkEvent.LoggingIn}、
 * {@link ClientPlayerNetworkEvent.LoggingOut}、{@link ClientTickEvent.Post} 与
 * {@link RegisterClientCommandsEvent}。</p>
 */
@EventBusSubscriber(modid = GunMod.MOD_ID, value = Dist.CLIENT)
public final class PackCompatibilityNotice {
    private static final Set<String> PENDING = new LinkedHashSet<>();
    private static final Set<String> ANNOUNCED = new HashSet<>();
    private static int delay;

    private PackCompatibilityNotice() {
    }

    public static void accept(Collection<String> names) {
        for (String name : names) {
            PENDING.add(name.replaceAll("[\\p{Cntrl}§]", ""));
        }
    }

    public static Set<String> announcedPacks() {
        return Set.copyOf(ANNOUNCED);
    }

    public static void reset() {
        PENDING.clear();
        ANNOUNCED.clear();
        delay = 0;
    }

    public static void register() {
        // 事件钩子由注解订阅，保留兼容入口。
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
    public static void onClientTick(ClientTickEvent.Post event) {
        var client = net.minecraft.client.Minecraft.getInstance();
        if (client.player == null || (delay > 0 && --delay > 0)) {
            return;
        }
        if (OtherConfig.HIDE_GUN_PACK_COMPATIBILITY_WARNING.get()) {
            return;
        }
        var fresh = PENDING.stream().filter(n -> !ANNOUNCED.contains(n)).toList();
        if (fresh.isEmpty()) {
            return;
        }
        ANNOUNCED.addAll(fresh);
        var guide = Component.translatable("message.tacz.pack_compatibility.guide")
                .withStyle(s -> s.withColor(ChatFormatting.GREEN).withUnderlined(true)
                        .withClickEvent(new ClickEvent.RunCommand("/tacz_pack_compat guide")));
        var dismiss = Component.translatable("message.tacz.pack_compatibility.dismiss")
                .withStyle(s -> s.withColor(ChatFormatting.GRAY)
                        .withClickEvent(new ClickEvent.RunCommand("/tacz_pack_compat dismiss")));
        client.player.sendSystemMessage(Component.translatable("message.tacz.pack_compatibility.notice",
                        String.join(", ", fresh))
                .withStyle(ChatFormatting.YELLOW).append(" ").append(guide).append(" ").append(dismiss));
    }

    @SubscribeEvent
    public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("tacz_pack_compat")
                .then(Commands.literal("guide").executes(ctx -> {
                    ctx.getSource().sendSystemMessage(Component.translatable("message.tacz.pack_compatibility.help"));
                    return 1;
                }))
                .then(Commands.literal("dismiss").executes(ctx -> {
                    OtherConfig.HIDE_GUN_PACK_COMPATIBILITY_WARNING.set(true);
                    ConfigPersist.saveAll();
                    ctx.getSource().sendSystemMessage(Component.translatable("message.tacz.pack_compatibility.hidden"));
                    return 1;
                })));
    }
}
