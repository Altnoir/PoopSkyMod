package com.altnoir.poopsky.impl.network;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.client.renderer.VoidBlackHoleRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record VoidBlackHolePayload(boolean active, long activationTick, int radiusDegrees,
                                   int penrosePreviewStage, int penroseBuiltStage) implements CustomPacketPayload {
    public static final Type<VoidBlackHolePayload> TYPE = new Type<>(PoopSky.loc("void_black_hole"));
    public static final StreamCodec<FriendlyByteBuf, VoidBlackHolePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, VoidBlackHolePayload::active,
            ByteBufCodecs.VAR_LONG, VoidBlackHolePayload::activationTick,
            ByteBufCodecs.VAR_INT, VoidBlackHolePayload::radiusDegrees,
            ByteBufCodecs.VAR_INT, VoidBlackHolePayload::penrosePreviewStage,
            ByteBufCodecs.VAR_INT, VoidBlackHolePayload::penroseBuiltStage,
            VoidBlackHolePayload::new
    );

    public static void handle(VoidBlackHolePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> VoidBlackHoleRenderer.setState(
                payload.active(), payload.activationTick(), payload.radiusDegrees(),
                payload.penrosePreviewStage(), payload.penroseBuiltStage()));
    }

    @Override
    public Type<VoidBlackHolePayload> type() {
        return TYPE;
    }
}
