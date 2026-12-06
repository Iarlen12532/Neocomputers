package com.neocomputers.network;

import com.neocomputers.NeoComputers;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Servidor -> cliente: frame completo do gabinete em pos (RGB comprimido com zlib). */
public record FramePayload(BlockPos pos, int w, int h, byte[] data) implements CustomPacketPayload {
    public static final Type<FramePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(NeoComputers.MOD_ID, "frame"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FramePayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, FramePayload::pos,
            ByteBufCodecs.VAR_INT, FramePayload::w,
            ByteBufCodecs.VAR_INT, FramePayload::h,
            ByteBufCodecs.BYTE_ARRAY, FramePayload::data,
            FramePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
