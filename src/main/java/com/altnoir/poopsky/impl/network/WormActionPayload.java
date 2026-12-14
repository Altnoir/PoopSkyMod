package com.altnoir.poopsky.impl.network;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.impl.WormNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record WormActionPayload(BlockPos pos, UUID id, int action) implements CustomPacketPayload {
    public static final int REVERSE = -1, PAUSE = -2, MODE = -3, REMOVE = -4, CLEAR = -5;
    public static final Type<WormActionPayload> TYPE = new Type<>(PoopSky.loc("worm_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, WormActionPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, WormActionPayload::pos,
            UUIDUtil.STREAM_CODEC, WormActionPayload::id,
            ByteBufCodecs.VAR_INT, WormActionPayload::action, WormActionPayload::new);

    public static void handle(WormActionPayload packet, IPayloadContext context) {
        context.enqueueWork(() -> packet.apply((ServerPlayer) context.player()));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private void apply(ServerPlayer player) {
        var level = player.serverLevel();
        if (!player.isAlive() || !player.mayBuild() || !player.canInteractWithBlock(pos, 1)
                || !level.mayInteract(player, pos) || WormNetwork.Port.at(level, pos) == null) return;
        var network = WormNetwork.get(level);
        for (var link : network.links(pos)) {
            if (!link.id.equals(id) || !level.mayInteract(player, link.other(pos).pos())) continue;
            switch (action) {
                case REMOVE -> {
                    network.remove(level, link, pos);
                    return;
                }
                case REVERSE -> {
                    var port = link.from;
                    link.from = link.to;
                    link.to = port;
                    link.pulse = 0;
                    link.cargo = Items.AIR;
                    link.displayFluid = FluidStack.EMPTY;
                }
                case PAUSE -> {
                    link.paused = !link.paused;
                    if (link.paused && !link.displayFluid.isEmpty()) {
                        link.displayFluid = FluidStack.EMPTY;
                        link.pulse = level.getGameTime();
                    }
                }
                case MODE -> link.deny = !link.deny;
                case CLEAR -> link.filters.clear();
                default -> {
                    if (action >= 36 && action < 36 + link.filters.size()) {
                        link.filters.remove(action - 36);
                        network.update(level, link);
                        return;
                    }
                    if (action < 0 || action >= 36 || link.kind == 2) return;
                    var stack = player.getInventory().getItem(action);
                    if (stack.isEmpty()) return;
                    String key = link.kind == 0 ? BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()
                            : FluidUtil.getFluidContained(stack)
                            .map(fluid -> BuiltInRegistries.FLUID.getKey(fluid.getFluid()).toString()).orElse("");
                    if (key.isEmpty()) return;
                    if (!link.filters.remove(key) && link.filters.size() < 9) link.filters.add(key);
                }
            }
            network.update(level, link);
            return;
        }
    }
}
