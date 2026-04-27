package com.hr1.silhouette.command;

import com.hr1.silhouette.horror.HorrorPhase;
import com.hr1.silhouette.horror.HorrorProfile;
import com.hr1.silhouette.horror.HorrorStateManager;
import com.hr1.silhouette.text.SilhouetteText;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class HorrorCommands {
    private HorrorCommands() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> dispatcher.register(
            Commands.literal("silhouette")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("status").executes(HorrorCommands::executeStatus))
                .then(Commands.literal("invite").executes(HorrorCommands::executeInvite))
                .then(Commands.literal("spawn").executes(HorrorCommands::executeSpawn))
                .then(Commands.literal("plain").executes(HorrorCommands::executePlain))
                .then(Commands.literal("reset").executes(HorrorCommands::executeReset))
                .then(Commands.literal("fear")
                    .then(Commands.argument("value", IntegerArgumentType.integer(0, 999)).executes(HorrorCommands::executeFear)))
                .then(Commands.literal("phase")
                    .then(Commands.argument("value", StringArgumentType.word()).executes(HorrorCommands::executePhase)))
        ));
    }

    private static int executeInvite(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        HorrorStateManager.invite(player);
        context.getSource().sendSuccess(() -> Component.literal(SilhouetteText.commandInvited()), false);
        return 1;
    }

    private static int executeSpawn(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        if (!HorrorStateManager.profile(player).phase().isActive()) {
            HorrorStateManager.invite(player);
        } else {
            HorrorStateManager.spawnSilhouette(player, true);
        }
        context.getSource().sendSuccess(() -> Component.literal(SilhouetteText.commandSpawned()), false);
        return 1;
    }

    private static int executePlain(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        HorrorProfile profile = HorrorStateManager.profile(player);
        if (!(player.level() instanceof net.minecraft.server.level.ServerLevel serverLevel)) {
            return 0;
        }

        if (!profile.phase().isActive()) {
            HorrorStateManager.invite(player);
        }

        HorrorStateManager.openPlainRealm(serverLevel, player, profile, true);
        context.getSource().sendSuccess(() -> Component.literal(SilhouetteText.commandPlainOpened()), false);
        return 1;
    }

    private static int executeStatus(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        HorrorProfile profile = HorrorStateManager.profile(player);
        context.getSource().sendSuccess(
            () -> Component.literal(SilhouetteText.commandStatus(
                profile.phase().wireName(),
                profile.fear(),
                profile.phaseTicks()
            )),
            false
        );
        return 1;
    }

    private static int executeReset(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        HorrorStateManager.reset(player);
        context.getSource().sendSuccess(() -> Component.literal(SilhouetteText.commandReset()), false);
        return 1;
    }

    private static int executeFear(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        int value = IntegerArgumentType.getInteger(context, "value");
        HorrorStateManager.setFear(player, value);
        context.getSource().sendSuccess(() -> Component.literal(SilhouetteText.commandFearSet(value)), false);
        return 1;
    }

    private static int executePhase(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String raw = StringArgumentType.getString(context, "value");
        HorrorPhase phase = HorrorPhase.tryParse(raw);

        if (phase == null) {
            context.getSource().sendSuccess(() -> Component.literal(SilhouetteText.commandUnknownPhase(raw)), false);
            return 0;
        }

        HorrorStateManager.forcePhase(player, phase);
        context.getSource().sendSuccess(() -> Component.literal(SilhouetteText.commandPhaseSet(phase.wireName())), false);
        return 1;
    }
}
