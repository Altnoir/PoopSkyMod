package com.altnoir.poopsky.impl.network;

import com.altnoir.poopsky.PoopSky;
import com.altnoir.poopsky.client.renderer.VoidBlackHoleRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record VoidBlackHolePayload(boolean active) implements CustomPacketPayload {
    public static final Type<VoidBlackHolePayload> TYPE = new Type<>(PoopSky.loc("void_black_hole"));
    public static final StreamCodec<FriendlyByteBuf, VoidBlackHolePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, VoidBlackHolePayload::active,
            VoidBlackHolePayload::new
    );

    public static void handle(VoidBlackHolePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> VoidBlackHoleRenderer.setActive(payload.active()));
    }

    @Override
    public Type<VoidBlackHolePayload> type() {
        return TYPE;
    }
}
