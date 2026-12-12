package com.neocomputers.client;

import com.neocomputers.NeoComputers;
import com.neocomputers.core.inventory.ServerInventory;
import com.neocomputers.core.item.ServerBoardItem;
import com.neocomputers.core.menu.ServerMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Interface do servidor: uma linha por placa empilhada; slots de chip aparecem so quando a placa libera o slot. */
public class ServerScreen extends AbstractContainerScreen<ServerMenu> {
    private static final ResourceLocation ICON_DISK = ResourceLocation.fromNamespaceAndPath(NeoComputers.MOD_ID, "textures/gui/icon_disk.png");
    private static final ResourceLocation SLOT = tex("slot");
    private static final ResourceLocation BOARD = tex("icon_board");
    private static final ResourceLocation ICON_CPU = tex("icon_cpu"), ICON_MEM = tex("icon_memory"),
            ICON_GPU = tex("icon_gpu"), ICON_EEPROM = tex("icon_eeprom");
    private PowerButton power;

    private static ResourceLocation tex(String n) {
        return ResourceLocation.fromNamespaceAndPath(NeoComputers.MOD_ID, "textures/gui/" + n + ".png");
    }

    public ServerScreen(ServerMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        imageWidth = 176;
        imageHeight = 214;
        inventoryLabelY = 121;
    }

    @Override
    protected void init() {
        super.init();
        power = addRenderableWidget(new PowerButton(leftPos + 152, topPos + 46, menu::powered, () -> {
            if (minecraft != null && minecraft.gameMode != null)
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
        }));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (power != null) power.setTooltip(Tooltip.create(Component.literal(menu.powered() ? "Desligar" : "Ligar")));
    }

    private static String boardName(ServerBoardItem.Kind k) {
        return switch (k) {
            case COMPUTE -> "Computacao";
            case GRAPHICS -> "Grafica";
            case LINK -> "Enlace";
            case STORAGE -> "Armazenamento";
        };
    }

    @Override
    protected void renderBg(GuiGraphics g, float pt, int mx, int my) {
        int x = leftPos, y = topPos;
        // painel cinza estilo OC
        g.fill(x, y, x + imageWidth, y + imageHeight, 0xFFC6C6C6);
        g.fill(x, y, x + imageWidth, y + 1, 0xFFFFFFFF);
        g.fill(x, y, x + 1, y + imageHeight, 0xFFFFFFFF);
        g.fill(x, y + imageHeight - 1, x + imageWidth, y + imageHeight, 0xFF555555);
        g.fill(x + imageWidth - 1, y, x + imageWidth, y + imageHeight, 0xFF555555);
        ServerInventory parts = menu.parts();
        for (int b = 0; b < ServerInventory.BOARDS; b++) {
            int ry = y + ServerMenu.ROW_Y0 + b * ServerMenu.ROW_H;
            g.fill(x + 30, ry - 2, x + 150, ry + 20, parts.boardKind(b) == null ? 0x22000000 : 0x33305080);
            if (parts.boardKind(b) == ServerBoardItem.Kind.LINK) {
                g.drawString(font, "Enlace: liga a outros servidores", x + 34, ry + 5, 0x205050, false);
            } else if (parts.boardKind(b) == null) {
                g.drawString(font, "slot de placa vazio", x + 40, ry + 5, 0x707070, false);
            }
        }
        for (Slot s : menu.slots) {
            if (s instanceof ServerMenu.ChipSlot cs && !cs.isActive()) continue;
            int sx = x + s.x - 1, sy = y + s.y - 1;
            g.blit(SLOT, sx, sy, 0f, 0f, 18, 18, 18, 18);
            if (s.hasItem()) continue;
            ResourceLocation icon = null;
            if (s instanceof ServerMenu.ChipSlot cs) {
                icon = parts.boardKind(cs.board) == ServerBoardItem.Kind.STORAGE ? ICON_DISK
                        : cs.k == ServerInventory.CPU ? ICON_CPU : cs.k == ServerInventory.GPU ? ICON_GPU : ICON_MEM;
            } else if (s.index < ServerInventory.BOARDS) {
                icon = BOARD;
            } else if (s.index == ServerInventory.SIZE) {
                icon = ICON_EEPROM;
            } else if (s.index == ServerInventory.SIZE + 1) {
                icon = ICON_DISK;
            }
            if (icon != null) g.blit(icon, sx + 1, sy + 1, 0f, 0f, 16, 16, 16, 16);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mx, int my) {
        g.drawString(font, title, 8, 6, 0x404040, false);
        String st = !menu.powered() ? (menu.missing() != 0 ? "Falta pecas" : "Desligado")
                : menu.vmState() == 3 ? "Erro (veja o chat)" : menu.vmState() == 1 ? "Ligado" : "Iniciando...";
        g.drawString(font, st, 100, 6, menu.powered() ? 0x208020 : 0x404040, false);
        String foot = "Refrigeracao " + menu.cooling() + "%" + (menu.cluster() > 1 ? "   Cluster: " + menu.cluster() : "");
        g.drawString(font, foot, 8, 110, menu.cooling() >= 100 ? 0x208020 : 0xA06000, false);
        g.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 0x404040, false);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        super.render(g, mx, my, pt);
        renderTooltip(g, mx, my);
    }
}
