package com.altnoir.poopsky.impl.command;

import com.altnoir.poopsky.impl.PenroseProgress;
import com.altnoir.poopsky.impl.VoidBlackHoleSavedData;
import com.altnoir.poopsky.impl.network.PlayAnimationPayload;
import com.altnoir.poopsky.impl.network.PoAnimation;
import com.altnoir.poopsky.init.PoBlocks;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class PoCommands {
    private PoCommands() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("poopsky")
                        .then(Commands.literal("animation")
                                .then(animation(PoAnimation.INTRO))
                                .then(animation(PoAnimation.POEM)))
                        .then(Commands.literal("void")
                                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                                .then(Commands.literal("blackHole")
                                        .executes(context -> showVoidBlackHoleStatus(context.getSource()))
                                        .then(Commands.argument("enabled", BoolArgumentType.bool())
                                                .executes(context -> setVoidBlackHole(
                                                        context.getSource(), BoolArgumentType.getBool(context, "enabled")))))
                                .then(Commands.literal("penrose")
                                        .then(Commands.argument("stage", IntegerArgumentType.integer(0, PenroseProgress.MAX_STAGE))
                                                .executes(context -> setPenrosePreviewStage(
                                                        context.getSource(), IntegerArgumentType.getInteger(context, "stage"))))))
        );
    }

    private static int setVoidBlackHole(CommandSourceStack source, boolean active) {
        var server = source.getServer();
        VoidBlackHoleSavedData.get(server).setActive(server, active);
        showVoidBlackHoleStatus(source);
        return 1;
    }

    private static int showVoidBlackHoleStatus(CommandSourceStack source) {
        var blackHole = VoidBlackHoleSavedData.get(source.getServer());
        boolean active = blackHole.isActive();
        var message = PoBlocks.BLACK_HOLE.get().getName()
                .append(" ")
                .append(active ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF);
        if (active) {
            message.append(" · " + blackHole.getRadiusDegrees() + "°");
        }
        source.sendSuccess(() -> message, false);
        return active ? 1 : 0;
    }

    private static int setPenrosePreviewStage(CommandSourceStack source, int stage) {
        var server = source.getServer();
        var blackHole = VoidBlackHoleSavedData.get(server);
        blackHole.setActive(server, true);
        blackHole.setPenrosePreviewStage(stage);
        source.sendSuccess(() -> Component.literal(stage == 0
                ? "Penrose preview disabled"
                : "Penrose preview " + stage + "/" + PenroseProgress.MAX_STAGE), false);
        return 1;
    }

    private static LiteralArgumentBuilder<CommandSourceStack> animation(PoAnimation animation) {
        return Commands.literal(animation.serializedName())
                .executes(context -> {
                    PacketDistributor.sendToPlayer(
                            context.getSource().getPlayerOrException(),
                            new PlayAnimationPayload(animation)
                    );
                    return 1;
                });
    }
}
