package com.altnoir.poopsky.impl.network;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.client.renderer.TransferCamera;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record TransferViewPayload(Phase phase, BlockPos destination, boolean crossDimension) implements CustomPacketPayload {
    public static final int LIFT_TICKS = 26;
    public static final int HALF_PAN_TICKS = 12;
    public static final int TRANSFER_TICK = LIFT_TICKS + HALF_PAN_TICKS;
    public static final Type<TransferViewPayload> TYPE = new Type<>(PoopSky.loc("transfer_view"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TransferViewPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(id -> Phase.values()[id], Phase::ordinal), TransferViewPayload::phase,
            BlockPos.STREAM_CODEC, TransferViewPayload::destination,
            ByteBufCodecs.BOOL, TransferViewPayload::crossDimension, TransferViewPayload::new);

    public static void handle(TransferViewPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> TransferCamera.receive(payload));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public enum Phase { LIFT, LAND, CANCEL, DEATH }
}
