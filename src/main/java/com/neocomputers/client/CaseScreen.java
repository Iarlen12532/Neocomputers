package com.neocomputers.client;

import com.neocomputers.NeoComputers;
import com.neocomputers.core.inventory.CaseInventory;
import com.neocomputers.core.menu.CaseMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Interface do gabinete, no estilo do OpenComputers (fundo, slot e botao sao texturas CC0 do OC). */
public class CaseScreen extends AbstractContainerScreen<CaseMenu> {
    private static final ResourceLocation BG = tex("background");
    private static final ResourceLocation SLOT = tex("slot");
    private static final ResourceLocation[] ICONS = {tex("icon_gpu"), tex("icon_gpu"), tex("icon_gpu"),
            tex("icon_cpu"), tex("icon_memory"), tex("icon_memory"), tex("icon_eeprom"), tex("icon_disk"), tex("icon_disk")};
    private PowerButton power;

    private static ResourceLocation tex(String n) {
        return ResourceLocation.fromNamespaceAndPath(NeoComputers.MOD_ID, "textures/gui/" + n + ".png");
    }

    public CaseScreen(CaseMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void init() {
        super.init();
        power = addRenderableWidget(new PowerButton(leftPos + 152, topPos + 52, menu::isOn, () -> {
            if (minecraft != null && minecraft.gameMode != null)
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
        }));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (power != null) power.setTooltip(Tooltip.create(Component.literal(menu.isOn() ? "Desligar" : "Ligar")));
    }

    private String missingText() {
        int m = menu.missing();
        StringBuilder sb = new StringBuilder();
        if ((m & 1) != 0) sb.append("CPU ");
        if ((m & 2) != 0) sb.append("RAM ");
        if ((m & 4) != 0) sb.append("EEPROM");
        return sb.toString().trim().replace(" ", ", ");
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        g.blit(BG, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        for (int i = 0; i < CaseInventory.SIZE; i++) {
            int x = leftPos + CaseMenu.PART_SLOTS[i][0] - 1, y = topPos + CaseMenu.PART_SLOTS[i][1] - 1;
            g.blit(SLOT, x, y, 0f, 0f, 18, 18, 18, 18);
            if (menu.slots.get(i).getItem().isEmpty()) {
                g.blit(ICONS[i], x + 1, y + 1, 0f, 0f, 16, 16, 16, 16); // silhueta do que vai no slot
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, 8, 5, 0x404040, false);
        boolean missing = !menu.isOn() && menu.missing() != 0;
        String line1;
        int color = 0x404040;
        if (missing) { line1 = "Falta:"; color = 0xA02020; }
        else if (!menu.isOn()) line1 = menu.state() == 3 ? "Erro (veja o chat)" : "Desligado";
        else line1 = switch (menu.state()) { case 1 -> "Ligado"; case 3 -> "Erro (veja o chat)"; default -> "Iniciando..."; };
        g.drawString(font, line1, 104, 20, color, false);
        if (missing) {
            int y = 32;
            for (String part : missingText().split(", ")) { g.drawString(font, part, 104, y, 0xA02020, false); y += 10; }
        }
        g.drawString(font, playerInventoryTitle, 8, 72, 0x404040, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
    }
}
