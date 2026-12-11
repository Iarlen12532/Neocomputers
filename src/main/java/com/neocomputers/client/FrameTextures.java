package com.neocomputers.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.neocomputers.NeoComputers;
import com.neocomputers.network.FrameCodec;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

/** Texturas dinamicas dos frames recebidos, por posicao do gabinete. So no cliente. */
public final class FrameTextures {
    public static final class Frame {
        public final DynamicTexture tex;
        public final ResourceLocation id;
        public final int w, h;
        Frame(DynamicTexture tex, ResourceLocation id, int w, int h) { this.tex = tex; this.id = id; this.w = w; this.h = h; }
    }

    private static final Map<BlockPos, Frame> FRAMES = new HashMap<>();

    public static Frame get(BlockPos pos) { return FRAMES.get(pos); }

    public static void update(BlockPos pos, int w, int h, byte[] z) {
        byte[] rgb = FrameCodec.decompress(z, w, h);
        if (rgb == null) return;
        Frame f = FRAMES.get(pos);
        if (f == null || f.w != w || f.h != h) {
            if (f != null) f.tex.close();
            DynamicTexture t = new DynamicTexture(w, h, false);
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath(NeoComputers.MOD_ID,
                    "frame/" + pos.getX() + "_" + pos.getY() + "_" + pos.getZ());
            Minecraft.getInstance().getTextureManager().register(id, t);
            t.bind();
            t.setFilter(false, false); // pixels nitidos
            f = new Frame(t, id, w, h);
            FRAMES.put(pos.immutable(), f);
        }
        NativeImage img = f.tex.getPixels();
        if (img == null) return;
        int i = 0;
        boolean key = pos.equals(com.neocomputers.phone.PhoneManager.POS);   // celular: magenta puro = transparente (visor da camera)
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int r = rgb[i++] & 0xFF, g = rgb[i++] & 0xFF, b = rgb[i++] & 0xFF;
                if (key && r == 255 && g == 0 && b == 255) { img.setPixelRGBA(x, y, 0); continue; }
                img.setPixelRGBA(x, y, 0xFF000000 | (b << 16) | (g << 8) | r); // ABGR
            }
        }
        f.tex.upload();
    }

    public static void clear() {
        for (Frame f : FRAMES.values()) f.tex.close();
        FRAMES.clear();
    }

    private FrameTextures() {}
}
