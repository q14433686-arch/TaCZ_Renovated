package com.tacz.guns.command.sub;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.tacz.guns.resource.PackConvertor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

public class ConvertCommand {
    private static final String CONVERT_NAME = "convert";

    public static LiteralArgumentBuilder<CommandSourceStack> get() {
        LiteralArgumentBuilder<CommandSourceStack> reload = Commands.literal(CONVERT_NAME);
        reload.executes(ConvertCommand::convert);
        // 1.2.0：通用转换（任意来源目录 → tacz 结构），带进度与冲突报告。
        reload.then(UniversalConvertCommand.get());
        return reload;
    }

    private static int convert(CommandContext<CommandSourceStack> context) {
        if (net.neoforged.fml.loading.FMLEnvironment.getDist() == Dist.CLIENT)
            PackConvertor.convert(context.getSource());
        return Command.SINGLE_SUCCESS;
    }
}
