package com.neocomputers.network;

import com.neocomputers.NeoComputers;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Cliente -> servidor: foto tirada pela camera do celular (RGB 60x108 comprimido com zlib). */
public record PhotoPayload(byte[] data) implements CustomPacketPayload {
    public static final int W = 60, H = 108, MAX_BYTES = 30_000;
    public static final Type<PhotoPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(NeoComputers.MOD_ID, "photo"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PhotoPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.byteArray(MAX_BYTES), PhotoPayload::data,
            PhotoPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
