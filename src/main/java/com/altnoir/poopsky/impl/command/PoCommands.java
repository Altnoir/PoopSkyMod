package com.altnoir.poopsky.impl.command;

import com.altnoir.poopsky.impl.VoidBlackHoleSavedData;
import com.altnoir.poopsky.impl.network.PlayAnimationPayload;
import com.altnoir.poopsky.impl.network.PoAnimation;
import com.altnoir.poopsky.init.PoBlocks;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.CommonComponents;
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
                        .then(Commands.literal("void_black_hole")
                                .requires(source -> source.hasPermission(2))
                                .executes(context -> showVoidBlackHoleStatus(context.getSource()))
                                .then(Commands.literal("on")
                                        .executes(context -> setVoidBlackHole(context.getSource(), true)))
                                .then(Commands.literal("off")
                                        .executes(context -> setVoidBlackHole(context.getSource(), false))))
        );
    }

    private static int setVoidBlackHole(CommandSourceStack source, boolean active) {
        VoidBlackHoleSavedData.get(source.getServer()).setActive(active);
        showVoidBlackHoleStatus(source);
        return 1;
    }

    private static int showVoidBlackHoleStatus(CommandSourceStack source) {
        boolean active = VoidBlackHoleSavedData.get(source.getServer()).isActive();
        source.sendSuccess(() -> PoBlocks.BLACK_HOLE.get().getName()
                .append(" ")
                .append(active ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF), false);
        return active ? 1 : 0;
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
