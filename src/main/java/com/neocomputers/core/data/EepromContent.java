package com.neocomputers.core.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Conteudo gravado num item EEPROM. */
public record EepromContent(String code, String label, String data) {
    public static final Codec<EepromContent> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.fieldOf("code").forGetter(EepromContent::code),
            Codec.STRING.fieldOf("label").forGetter(EepromContent::label),
            Codec.STRING.fieldOf("data").forGetter(EepromContent::data)
    ).apply(i, EepromContent::new));

    public static final StreamCodec<ByteBuf, EepromContent> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, EepromContent::code,
            ByteBufCodecs.STRING_UTF8, EepromContent::label,
            ByteBufCodecs.STRING_UTF8, EepromContent::data,
            EepromContent::new);
}
