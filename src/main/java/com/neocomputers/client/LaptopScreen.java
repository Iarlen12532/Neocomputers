package com.neocomputers.client;

import com.neocomputers.NeoComputers;
import com.neocomputers.core.block.CompactComputerBlock;
import com.neocomputers.core.block.LaptopModel;
import com.neocomputers.core.item.ComponentItem;
import com.neocomputers.core.menu.LaptopMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Interface simples da parte interna do notebook (mesmo visual da interface do gabinete). */
public class LaptopScreen extends AbstractContainerScreen<LaptopMenu> {
    private static final ResourceLocation BG = tex("background");
    private static final ResourceLocation SLOT = tex("slot");
    private static final ResourceLocation ICON_CPU = tex("icon_cpu");
    private PowerButton power;

    private static ResourceLocation tex(String n) {
        return ResourceLocation.fromNamespaceAndPath(NeoComputers.MOD_ID, "textures/gui/" + n + ".png");
    }

    public LaptopScreen(LaptopMenu menu, Inventory inv, Component title) {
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

    private LaptopModel model() {
        if (minecraft != null && minecraft.level != null
                && minecraft.level.getBlockState(menu.pos()).getBlock() instanceof CompactComputerBlock b) return b.model();
        return LaptopModel.GAMING;
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        g.blit(BG, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        int x = leftPos + LaptopMenu.CPU_X - 1, y = topPos + LaptopMenu.CPU_Y - 1;
        g.blit(SLOT, x, y, 0f, 0f, 18, 18, 18, 18);
        if (menu.slots.get(0).getItem().isEmpty()) g.blit(ICON_CPU, x + 1, y + 1, 0f, 0f, 16, 16, 16, 16);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        LaptopModel m = model();
        g.drawString(font, title, 8, 5, 0x404040, false);
        g.drawString(font, "Processador", 8, 22, 0x404040, false);
        ItemStack cpu = menu.slots.get(0).getItem();
        if (cpu.getItem() instanceof ComponentItem ci) {
            g.drawString(font, "Tier " + ci.tier() + "  (x" + ComponentItem.cpuMultiplier(ci.tier()) + ")", 8, 54, 0x206020, false);
        } else {
            g.drawString(font, "Vazio: coloque um", 8, 50, 0xA02020, false);
            g.drawString(font, "processador", 8, 60, 0xA02020, false);
        }
        g.drawString(font, m.memoryKb + " KB  " + m.maxW + "x" + m.maxH, 8, 72 - 0, 0x707070, false);
        String st;
        int color = 0x404040;
        if (!menu.isOn() && menu.missingCpu()) { st = "Falta CPU"; color = 0xA02020; }
        else if (!menu.isOn()) st = menu.state() == 3 ? "Erro (veja o chat)" : "Desligado";
        else st = switch (menu.state()) { case 1 -> "Ligado"; case 3 -> "Erro (veja o chat)"; default -> "Iniciando..."; };
        g.drawString(font, st, 104, 20, color, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
    }
}
