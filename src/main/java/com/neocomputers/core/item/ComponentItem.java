package com.neocomputers.core.item;

import com.neocomputers.core.block.CompactComputerBlock;
import com.neocomputers.core.data.EepromContent;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import com.neocomputers.core.registry.ModDataComponents;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Pecas do computador: CPU, memoria, placa de video e EEPROM. */
public class ComponentItem extends Item {
    public enum Kind { CPU, MEMORY, GPU, EEPROM, STORAGE }

    private final Kind kind;
    private final int tier;

    public ComponentItem(Properties props, Kind kind, int tier) {
        super(props);
        this.kind = kind;
        this.tier = tier;
    }

    public Kind kind() { return kind; }
    public int tier() { return tier; }

    public static double cpuMultiplier(int tier) { return switch (tier) { case 1 -> 1.0; case 2 -> 2.0; case 3 -> 4.0; default -> 0; }; }
    public static int memoryKb(int tier) { return switch (tier) { case 1 -> 256; case 2 -> 512; case 3 -> 1024; default -> 0; }; }
    /** Capacidade do disco em bytes: 1 = HD (4 MB), 2 = SSD (16 MB), 3 = SSD Pro (64 MB). */
    public static long storageBytes(int tier) { return switch (tier) { case 1 -> 4L << 20; case 2 -> 16L << 20; case 3 -> 64L << 20; default -> 0; }; }
    public static String storageName(int tier) { return tier == 1 ? "HD" : tier == 2 ? "SSD" : "SSD Pro"; }
    /** T3 = 960x400 = 160x50 celulas de texto (minimo exigido pelo instalador do MineOS). */
    public static int[] gpuMax(int tier) { return switch (tier) { case 1 -> new int[]{160, 100}; case 2 -> new int[]{320, 200}; case 3 -> new int[]{960, 400}; default -> new int[]{0, 0}; }; }

    /** Shift + clique num notebook com uma peca na mao: abre a parte interna (o clique normal com item ignora o bloco). */
    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext ctx) {
        Player p = ctx.getPlayer();
        if (p != null && p.isShiftKeyDown() && ctx.getLevel().getBlockState(ctx.getClickedPos()).getBlock() instanceof CompactComputerBlock) {
            return CompactComputerBlock.openInterior(ctx.getLevel(), ctx.getClickedPos(), p);
        }
        return InteractionResult.PASS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
        super.appendHoverText(stack, ctx, tip, flag);
        String s = switch (kind) {
            case CPU -> "Tier " + tier + "  -  instrucoes por tick: x" + cpuMultiplier(tier);
            case MEMORY -> "Tier " + tier + "  -  " + memoryKb(tier) + " KB";
            case GPU -> "Tier " + tier + "  -  resolucao maxima " + gpuMax(tier)[0] + "x" + gpuMax(tier)[1];
            case STORAGE -> {
                String id = stack.get(ModDataComponents.DISK.get());
                yield storageName(tier) + "  -  " + (storageBytes(tier) >> 20) + " MB"
                        + (id == null ? "  -  vazio" : "  -  disco " + id.substring(0, 8));
            }
            case EEPROM -> {
                EepromContent c = stack.get(ModDataComponents.EEPROM.get());
                yield c == null ? "BIOS Lua padrao" : c.label();
            }
        };
        tip.add(Component.literal(s).withStyle(ChatFormatting.GRAY));
    }
}
