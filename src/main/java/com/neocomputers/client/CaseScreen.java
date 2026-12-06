package com.neocomputers.client;

import com.neocomputers.core.menu.CaseMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Interface do gabinete: botao ligar/desligar + atalho para a tela/teclado. */
public class CaseScreen extends AbstractContainerScreen<CaseMenu> {
    private Button powerBtn;

    public CaseScreen(CaseMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void init() {
        super.init();
        powerBtn = addRenderableWidget(Button.builder(Component.literal("Ligar"), b -> press(0))
                .bounds(leftPos + 8, topPos + 22, 76, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Tela / Teclado"),
                        b -> minecraft.setScreen(new MonitorScreen(menu.pos())))
                .bounds(leftPos + 92, topPos + 22, 76, 20).build());
    }

    private void press(int id) {
        if (minecraft != null && minecraft.gameMode != null)
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (powerBtn != null) powerBtn.setMessage(Component.literal(menu.isOn() ? "Desligar" : "Ligar"));
    }

    private String status() {
        if (!menu.isOn()) return menu.state() == 3 ? "Erro (veja o chat)" : "Desligado";
        return switch (menu.state()) {
            case 1 -> "Ligado";
            case 3 -> "Erro (veja o chat)";
            default -> "Iniciando...";
        };
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos;
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFF2B2F36);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + imageHeight - 2, 0xFFB9BCC2);
        g.fill(x + 2, y + 2, x + imageWidth - 2, y + 16, 0xFF3E4450);
        for (Slot s : menu.slots) {
            g.fill(x + s.x - 1, y + s.y - 1, x + s.x + 17, y + s.y + 17, 0xFF6B6F78);
            g.fill(x + s.x, y + s.y, x + s.x + 16, y + s.y + 16, 0xFF8B8E96);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, 8, 5, 0xFFFFFF, false);
        g.drawString(font, "Estado: " + status(), 8, 50, 0x30343B, false);
        g.drawString(font, playerInventoryTitle, 8, 72, 0x30343B, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
    }
}
