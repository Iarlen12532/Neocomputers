package com.neocomputers.client;

import com.neocomputers.core.data.PageContent;
import com.neocomputers.core.registry.ModDataComponents;
import java.util.Base64;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Leitura de uma pagina impressa. */
public class PageScreen extends Screen {
    private final PageContent page;
    private final byte[] img;

    public PageScreen(ItemStack stack) {
        super(Component.literal("Pagina"));
        PageContent p = stack.get(ModDataComponents.PAGE.get());
        this.page = p != null ? p : new PageContent(List.of(), 0, 0, "");
        byte[] raw = new byte[0];
        try { raw = Base64.getDecoder().decode(page.imgB64()); } catch (IllegalArgumentException ignored) { }
        this.img = raw;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g, mx, my, pt);
        int w = Math.min(width - 20, 220), h = height - 20;
        int x = (width - w) / 2, y = 10;
        g.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0xFF5A5650);
        g.fill(x, y, x + w, y + h, 0xFFF3F0E6);
        int ty = y + 8;
        for (String line : page.lines()) {
            for (var seq : font.split(Component.literal(line), w - 16)) {
                g.drawString(font, seq, x + 8, ty, 0xFF202020, false);
                ty += 10;
            }
            if (ty > y + h - 12) break;
        }
        int iw = page.imgW(), ih = page.imgH();
        if (iw > 0 && img.length >= iw * ih * 3) {
            int s = Math.max(1, Math.min((w - 16) / iw, (y + h - ty - 8) / ih));
            if (ty + ih * s <= y + h) {
                for (int j = 0; j < ih; j++)
                    for (int i = 0; i < iw; i++) {
                        int o = (j * iw + i) * 3;
                        int c = 0xFF000000 | ((img[o] & 0xFF) << 16) | ((img[o + 1] & 0xFF) << 8) | (img[o + 2] & 0xFF);
                        g.fill(x + 8 + i * s, ty + j * s, x + 8 + (i + 1) * s, ty + (j + 1) * s, c);
                    }
            }
        }
    }
}
