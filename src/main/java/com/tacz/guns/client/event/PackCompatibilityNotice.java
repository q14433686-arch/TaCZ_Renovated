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

/** Client-owned preference: a remote server cannot alter local TOML or dismiss for everyone.
 *
 * <p>NeoForge adaptation of the sister line's Fabric {@code ClientPlayConnectionEvents}/{@code ClientTickEvents}/
 * {@code ClientCommandRegistrationCallback}: connection join → {@link ClientPlayerNetworkEvent.LoggingIn}
 * (reset + arm), end-of-tick notice → {@link ClientTickEvent.Post}, client command → {@link RegisterClientCommandsEvent}.
 * The sister resets on connection INIT and arms on JOIN; folding both into LoggingIn keeps the per-connection
 * "fresh notice after each join" behaviour while staying on the game bus.</p>
 */
@EventBusSubscriber(modid = GunMod.MOD_ID, value = Dist.CLIENT)
public final class PackCompatibilityNotice {
    private static final Set<String> pending = new LinkedHashSet<>();
    private static final Set<String> announced = new HashSet<>();
    private static int delay;

    private PackCompatibilityNotice() {
    }

    /** All callers run on the client thread; names are displayed as plain text, never commands. */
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

    @SubscribeEvent
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        reset();
        delay = 20;
        accept(GunPackLoader.INSTANCE.getPacksNeedingConversion(PackType.CLIENT_RESOURCES));
    }

    @SubscribeEvent
    public static void onClientTickPost(ClientTickEvent.Post event) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || (delay > 0 && --delay > 0)) return;
        if (OtherConfig.HIDE_GUN_PACK_COMPATIBILITY_WARNING.get()) return;
        var fresh = pending.stream().filter(name -> !announced.contains(name)).toList();
        if (fresh.isEmpty()) return;
        announced.addAll(fresh);
        var guide = Component.translatable("message.tacz.pack_compatibility.guide").withStyle(style -> style
                .withColor(ChatFormatting.GREEN).withUnderlined(true)
                .withClickEvent(new ClickEvent.RunCommand("/tacz_pack_compat guide")));
        var dismiss = Component.translatable("message.tacz.pack_compatibility.dismiss").withStyle(style -> style
                .withColor(ChatFormatting.GRAY).withClickEvent(new ClickEvent.RunCommand("/tacz_pack_compat dismiss")));
        // LocalPlayer has no sendSystemMessage in 1.21.11; this message belongs only to the local chat.
        client.gui.getChat().addMessage(Component.translatable("message.tacz.pack_compatibility.notice", String.join(", ", fresh))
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
                    CommonConfig.spec.save();
                    ctx.getSource().sendSystemMessage(Component.translatable("message.tacz.pack_compatibility.hidden"));
                    return 1;
                })));
    }
}
