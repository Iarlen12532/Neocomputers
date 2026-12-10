package com.neocomputers.network;

import com.neocomputers.NeoComputers;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Servidor -> cliente: o app de camera pediu uma foto (selfie = camera frontal). */
public record PhotoRequestPayload(boolean selfie) implements CustomPacketPayload {
    public static final Type<PhotoRequestPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(NeoComputers.MOD_ID, "photo_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PhotoRequestPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, PhotoRequestPayload::selfie,
            PhotoRequestPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
