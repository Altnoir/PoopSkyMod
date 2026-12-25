package com.altnoir.poopsky.impl.network;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.client.renderer.ChamberProjection;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ChamberViewPayload(BlockPos pos, CompoundTag view) implements CustomPacketPayload {
    public static final Type<ChamberViewPayload> TYPE = new Type<>(PoopSky.loc("chamber_view"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ChamberViewPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ChamberViewPayload::pos,
            ByteBufCodecs.COMPOUND_TAG, ChamberViewPayload::view, ChamberViewPayload::new);

    public static void handle(ChamberViewPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> ChamberProjection.receive(payload));
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
