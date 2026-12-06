package com.neocomputers.core;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.neocomputers.core.blockentity.ComputerCaseBlockEntity;
import com.neocomputers.vm.DefaultBios;
import com.neocomputers.vm.EepromData;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** Ate a Fase 3 (monitor/teclado), a entrada do computador e feita por comandos. */
public final class NCCommands {
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("nc")
                .then(Commands.literal("lua").then(Commands.argument("codigo", StringArgumentType.greedyString())
                        .executes(c -> signal(c, "lua", StringArgumentType.getString(c, "codigo")))))
                .then(Commands.literal("send").then(Commands.argument("texto", StringArgumentType.greedyString())
                        .executes(c -> signal(c, "chat", StringArgumentType.getString(c, "texto")))))
                .then(Commands.literal("eeprom").then(Commands.argument("codigo", StringArgumentType.greedyString())
                        .executes(c -> flash(c, StringArgumentType.getString(c, "codigo")))))
                .then(Commands.literal("grid").executes(NCCommands::grid))
                .then(Commands.literal("reset").executes(c -> flash(c, ""))));
    }

    private static ComputerCaseBlockEntity target(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ServerPlayer p = c.getSource().getPlayerOrException();
        HitResult hit = p.pick(6.0, 1.0f, false);
        if (hit instanceof BlockHitResult bh && p.level().getBlockEntity(bh.getBlockPos()) instanceof ComputerCaseBlockEntity be) {
            return be;
        }
        throw new SimpleCommandExceptionType(Component.literal("Olhe para um gabinete (ate 6 blocos).")).create();
    }

    private static int signal(CommandContext<CommandSourceStack> c, String name, String text) throws CommandSyntaxException {
        ComputerCaseBlockEntity be = target(c);
        String who = c.getSource().getPlayerOrException().getGameProfile().getName();
        if (!be.pushSignal(name, who, text)) {
            c.getSource().sendFailure(Component.literal("O computador esta desligado (clique direito para ligar)."));
            return 0;
        }
        return 1;
    }

    private static int grid(CommandContext<CommandSourceStack> c) throws CommandSyntaxException {
        ComputerCaseBlockEntity be = target(c);
        String info = be.gridInfo(c.getSource().getLevel());
        c.getSource().sendSuccess(() -> Component.literal(info), false);
        return 1;
    }

    private static int flash(CommandContext<CommandSourceStack> c, String code) throws CommandSyntaxException {
        ComputerCaseBlockEntity be = target(c);
        if (code.length() > EepromData.CODE_MAX) {
            c.getSource().sendFailure(Component.literal("Codigo grande demais (max " + EepromData.CODE_MAX + ")."));
            return 0;
        }
        if (!be.flashEeprom(code)) {
            c.getSource().sendFailure(Component.literal("O gabinete nao tem EEPROM."));
            return 0;
        }
        c.getSource().sendSuccess(() -> Component.literal(
                code.isEmpty() ? "EEPROM restaurada ao padrao. Desligue e ligue o computador."
                               : "EEPROM gravada. Desligue e ligue o computador."), false);
        return 1;
    }

    private NCCommands() {}
}
