package com.neocomputers.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import com.neocomputers.network.InputPayload;
import net.neoforged.neoforge.network.PacketDistributor;

/** Tela cheia do monitor: mostra o framebuffer e envia teclado/toque ao gabinete. */
public class MonitorScreen extends Screen {
    private final BlockPos casePos;
    private int rx, ry, rw, rh, fw = 1, fh = 1;

    public MonitorScreen(BlockPos casePos) {
        super(Component.literal("Monitor"));
        this.casePos = casePos;
    }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, width, height, 0xFF101418);
        FrameTextures.Frame f = FrameTextures.get(casePos);
        if (f == null) {
            g.drawCenteredString(font, "Sem sinal... (ligue o computador)", width / 2, height / 2, 0xFFAAAAAA);
            return;
        }
        fw = f.w; fh = f.h;
        float scale = Math.min((width - 16f) / f.w, (height - 16f) / f.h);
        rw = (int) (f.w * scale);
        rh = (int) (f.h * scale);
        rx = (width - rw) / 2;
        ry = (height - rh) / 2;
        g.blit(f.id, rx, ry, rw, rh, 0f, 0f, f.w, f.h, f.w, f.h);
    }

    @Override
    public boolean charTyped(char c, int mods) {
        PacketDistributor.sendToServer(new InputPayload(casePos, 0, c, 0, 0));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        int ch, code;
        switch (key) {
            case 257, 335 -> { ch = 13; code = 28; }   // Enter
            case 259 -> { ch = 8; code = 14; }          // Backspace
            case 258 -> { ch = 9; code = 15; }          // Tab
            case 261 -> { ch = 127; code = 211; }       // Delete
            case 265 -> { ch = 0; code = 200; }         // cima
            case 264 -> { ch = 0; code = 208; }         // baixo
            case 263 -> { ch = 0; code = 203; }         // esquerda
            case 262 -> { ch = 0; code = 205; }         // direita
            default -> { return super.keyPressed(key, scan, mods); } // ESC fecha a tela
        }
        PacketDistributor.sendToServer(new InputPayload(casePos, 0, ch, code, 0));
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (rw > 0 && mx >= rx && my >= ry && mx < rx + rw && my < ry + rh) {
            int x = (int) ((mx - rx) * fw / rw) + 1;
            int y = (int) ((my - ry) * fh / rh) + 1;
            PacketDistributor.sendToServer(new InputPayload(casePos, 1, x, y, button));
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }
}
