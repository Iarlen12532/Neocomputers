package com.neocomputers.core.item;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Placa de servidor: cada servidor aceita ate 4 placas empilhadas; cada tipo libera slots de chips diferentes. */
public class ServerBoardItem extends Item {
    public enum Kind {
        /** 1 CPU + 4 pentes de memoria. */
        COMPUTE("Placa de Computacao: 1 processador + 4 pentes de memoria"),
        /** 1 placa de video. */
        GRAPHICS("Placa Grafica: 1 placa de video"),
        /** Sem chips: liga este servidor a outros servidores (por encosto ou cabo de dados). */
        LINK("Placa de Enlace: liga este servidor a outros servidores"),
        /** 4 slots de HD/SSD (aparecem no sistema de arquivos do servidor). */
        STORAGE("Placa de Armazenamento: 4 slots de HD/SSD");

        public final String help;
        Kind(String help) { this.help = help; }
    }

    private final Kind kind;

    public ServerBoardItem(Properties props, Kind kind) {
        super(props);
        this.kind = kind;
    }

    public Kind kind() { return kind; }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        super.appendHoverText(stack, ctx, tip, flag);
        tip.add(Component.literal(kind.help).withStyle(ChatFormatting.GRAY));
    }
}
