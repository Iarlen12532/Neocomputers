package com.neocomputers.client;

import com.neocomputers.network.InputPayload;
import com.neocomputers.phone.PhoneManager;
import com.neocomputers.phone.PhoneSession;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

/** Tela do celular: moldura + framebuffer 144x256. Envia teclas e toques ao servidor. */
public class PhoneScreen extends Screen {
    private int rx, ry, rw, rh;

    public PhoneScreen() { super(Component.literal("Celular")); }

    @Override public boolean isPauseScreen() { return false; }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, width, height, 0xB0000000);
        float scale = Math.min((height - 40f) / PhoneSession.H, (width - 40f) / PhoneSession.W);
        rw = (int) (PhoneSession.W * scale);
        rh = (int) (PhoneSession.H * scale);
        rx = (width - rw) / 2;
        ry = (height - rh) / 2;
        // corpo do aparelho
        g.fill(rx - 8, ry - 16, rx + rw + 8, ry + rh + 16, 0xFF05070A);
        g.fill(rx - 7, ry - 15, rx + rw + 7, ry + rh + 15, 0xFF1C232C);
        g.fill(rx - 4, ry - 6, rx + rw + 4, ry + rh + 6, 0xFF05070A);
        g.fill(rx + rw / 2 - 12, ry - 11, rx + rw / 2 + 12, ry - 9, 0xFF3A4654); // alto-falante
        g.fill(rx + rw / 2 - 10, ry + rh + 8, rx + rw / 2 + 10, ry + rh + 10, 0xFF3A4654);
        FrameTextures.Frame f = FrameTextures.get(PhoneManager.POS);
        if (f == null) {
            g.fill(rx, ry, rx + rw, ry + rh, 0xFF000000);
            g.drawCenteredString(font, "Ligando...", width / 2, height / 2, 0xFFAAAAAA);
            return;
        }
        g.blit(f.id, rx, ry, rw, rh, 0f, 0f, f.w, f.h, f.w, f.h);
    }

    @Override
    public boolean charTyped(char c, int mods) {
        PacketDistributor.sendToServer(new InputPayload(PhoneManager.POS, 0, c, 0, 0));
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        int ch, code;
        switch (key) {
            case 257, 335 -> { ch = 13; code = 28; }
            case 259 -> { ch = 8; code = 14; }
            case 258 -> { ch = 9; code = 15; }
            case 265 -> { ch = 0; code = 200; }
            case 264 -> { ch = 0; code = 208; }
            case 263 -> { ch = 0; code = 203; }
            case 262 -> { ch = 0; code = 205; }
            default -> { return super.keyPressed(key, scan, mods); } // ESC fecha
        }
        PacketDistributor.sendToServer(new InputPayload(PhoneManager.POS, 0, ch, code, 0));
        return true;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (rw > 0 && mx >= rx && my >= ry && mx < rx + rw && my < ry + rh) {
            int x = (int) ((mx - rx) * PhoneSession.W / rw) + 1;
            int y = (int) ((my - ry) * PhoneSession.H / rh) + 1;
            PacketDistributor.sendToServer(new InputPayload(PhoneManager.POS, 1, x, y, button));
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public void removed() {
        PacketDistributor.sendToServer(new InputPayload(PhoneManager.POS, 2, 0, 0, 0)); // avisa: tela fechada
        super.removed();
    }
}
