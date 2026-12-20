package com.tacz.guns.command.sub;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.tacz.guns.client.resource.ClientAssetsManager;
import com.tacz.guns.resource.CommonAssetsManager;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import org.apache.commons.lang3.time.StopWatch;

import java.util.concurrent.TimeUnit;

public class ReloadCommand {
    private static final String RELOAD_NAME = "reload";

    public static LiteralArgumentBuilder<CommandSourceStack> get() {
        LiteralArgumentBuilder<CommandSourceStack> reload = Commands.literal(RELOAD_NAME);
        reload.executes(ReloadCommand::reloadAllPack);
        return reload;
    }

    private static int reloadAllPack(CommandContext<CommandSourceStack> context) {
        StopWatch watch = StopWatch.createStarted();
        {
            if (net.neoforged.fml.loading.FMLEnvironment.getDist() == Dist.CLIENT) ReloadCommand.reloadClient();
            CommonAssetsManager.reloadAllPack();
        }
        watch.stop();
        double time = watch.getTime(TimeUnit.MICROSECONDS) / 1000.0;
//        if (context.getSource().getEntity() instanceof ServerPlayer serverPlayer) {
//
//            if (OtherConfig.DEFAULT_PACK_DEBUG.get()) {
//                serverPlayer.displayClientMessage(Component.translatable("commands.tacz.reload.overwrite_off"), false);
//                serverPlayer.displayClientMessage(Component.translatable("commands.tacz.reload.overwrite_command.off"), false);
//            } else {
//                serverPlayer.displayClientMessage(Component.translatable("commands.tacz.reload.overwrite_on"), false);
//                serverPlayer.displayClientMessage(Component.translatable("commands.tacz.reload.overwrite_command.on"), false);
//                serverPlayer.displayClientMessage(Component.translatable("commands.tacz.reload.backup"), false);
//            }
//        }
//        GunMod.LOGGER.info("Model loading time: {} ms", time);
        context.getSource().sendSuccess(() -> Component.translatable("commands.tacz.reload.success", time), false);
        return Command.SINGLE_SUCCESS;
    }

    public static void reloadClient() {
        ClientAssetsManager.reloadAllPack();
    }
}
