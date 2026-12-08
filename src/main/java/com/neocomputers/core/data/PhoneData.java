package com.neocomputers.core.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Identidade de um celular (vive no proprio item): ID unico de 7 digitos e se tem chip SIM. */
public record PhoneData(String id, boolean sim) {
    public static final PhoneData EMPTY = new PhoneData("", false);

    public static final Codec<PhoneData> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("id").forGetter(PhoneData::id),
            Codec.BOOL.fieldOf("sim").forGetter(PhoneData::sim)
    ).apply(i, PhoneData::new));

    public static final StreamCodec<ByteBuf, PhoneData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, PhoneData::id,
            ByteBufCodecs.BOOL, PhoneData::sim,
            PhoneData::new);

    public PhoneData withSim(boolean s) { return new PhoneData(id, s); }
    public boolean hasId() { return !id.isEmpty(); }
}
