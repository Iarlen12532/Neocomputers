package com.neocomputers.network;

import com.neocomputers.NeoComputers;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Servidor -> cliente: liga/desliga a previa da camera e diz onde fica o visor na tela do celular (pixels 144x256). */
public record PhonePreviewPayload(boolean on, int x, int y, int w, int h, boolean selfie) implements CustomPacketPayload {
    public static final Type<PhonePreviewPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(NeoComputers.MOD_ID, "phone_preview"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PhonePreviewPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, PhonePreviewPayload::on,
            ByteBufCodecs.VAR_INT, PhonePreviewPayload::x,
            ByteBufCodecs.VAR_INT, PhonePreviewPayload::y,
            ByteBufCodecs.VAR_INT, PhonePreviewPayload::w,
            ByteBufCodecs.VAR_INT, PhonePreviewPayload::h,
            ByteBufCodecs.BOOL, PhonePreviewPayload::selfie,
            PhonePreviewPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
