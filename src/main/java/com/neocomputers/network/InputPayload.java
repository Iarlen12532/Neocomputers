package com.neocomputers.network;

import com.neocomputers.NeoComputers;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Cliente -> servidor. kind 0 = tecla (a=char, b=codigo); kind 1 = toque (a=x, b=y, c=botao). */
public record InputPayload(BlockPos pos, int kind, int a, int b, int c) implements CustomPacketPayload {
    public static final Type<InputPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(NeoComputers.MOD_ID, "input"));
    public static final StreamCodec<RegistryFriendlyByteBuf, InputPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, InputPayload::pos,
            ByteBufCodecs.VAR_INT, InputPayload::kind,
            ByteBufCodecs.VAR_INT, InputPayload::a,
            ByteBufCodecs.VAR_INT, InputPayload::b,
            ByteBufCodecs.VAR_INT, InputPayload::c,
            InputPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
