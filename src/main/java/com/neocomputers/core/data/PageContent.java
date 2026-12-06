package com.neocomputers.core.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.List;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** Pagina impressa: linhas de texto + imagem opcional (RGB em Base64, w*h*3 bytes, max 64x64). */
public record PageContent(List<String> lines, int imgW, int imgH, String imgB64) {
    public static final Codec<PageContent> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.STRING.listOf().fieldOf("lines").forGetter(PageContent::lines),
            Codec.INT.fieldOf("w").forGetter(PageContent::imgW),
            Codec.INT.fieldOf("h").forGetter(PageContent::imgH),
            Codec.STRING.fieldOf("img").forGetter(PageContent::imgB64)
    ).apply(i, PageContent::new));

    public static final StreamCodec<ByteBuf, PageContent> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), PageContent::lines,
            ByteBufCodecs.VAR_INT, PageContent::imgW,
            ByteBufCodecs.VAR_INT, PageContent::imgH,
            ByteBufCodecs.STRING_UTF8, PageContent::imgB64,
            PageContent::new);
}
