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
    private static final ResourceLocation[] ICONS = {tex("icon_cpu"), tex("icon_gpu"), tex("icon_disk")};
    private static final String[] NAMES = {"CPU", "GPU", "Disco"};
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
        for (int i = 0; i < LaptopMenu.PARTS; i++) {
            int x = leftPos + LaptopMenu.PART_X[i] - 1, y = topPos + LaptopMenu.PART_Y - 1;
            g.blit(SLOT, x, y, 0f, 0f, 18, 18, 18, 18);
            if (menu.slots.get(i).getItem().isEmpty()) g.blit(ICONS[i], x + 1, y + 1, 0f, 0f, 16, 16, 16, 16);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        LaptopModel m = model();
        g.drawString(font, title, 8, 5, 0x404040, false);
        for (int i = 0; i < LaptopMenu.PARTS; i++) g.drawString(font, NAMES[i], LaptopMenu.PART_X[i], 22, 0x404040, false);
        ItemStack cpu = menu.slots.get(0).getItem(), gpu = menu.slots.get(1).getItem(), disk = menu.slots.get(2).getItem();
        int cpuT = cpu.getItem() instanceof ComponentItem c ? c.tier() : 0;
        int gpuT = gpu.getItem() instanceof ComponentItem c ? c.tier() : 0;
        int[] res = ComponentItem.gpuMax(Math.max(1, gpuT));
        g.drawString(font, cpuT == 0 ? "Sem CPU" : "x" + ComponentItem.cpuMultiplier(cpuT), 8, 56, cpuT == 0 ? 0xA02020 : 0x206020, false);
        g.drawString(font, (gpuT == 0 ? "Integrada " : "T" + gpuT + " ") + res[0] + "x" + res[1], 52, 56, 0x206020, false);
        String d = disk.getItem() instanceof ComponentItem c && c.kind() == ComponentItem.Kind.STORAGE
                ? ComponentItem.storageName(c.tier()) + " " + (ComponentItem.storageBytes(c.tier()) >> 20) + "MB" : "Sem disco";
        g.drawString(font, d, 8, 68, 0x707070, false);
        g.drawString(font, m.memoryKb + " KB de RAM", 80, 68, 0x707070, false);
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
