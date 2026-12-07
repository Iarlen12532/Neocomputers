package com.neocomputers.client;

import com.neocomputers.core.blockentity.ComputerCaseBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;

public final class ClientHooks {
    /** Clique direito no monitor: abre a tela do gabinete encostado nele. */
    public static void openMonitor(Level level, BlockPos monitorPos) {
        Minecraft mc = Minecraft.getInstance();
        for (Direction d : Direction.values()) {
            BlockPos p = monitorPos.relative(d);
            if (level.getBlockEntity(p) instanceof ComputerCaseBlockEntity) {
                mc.setScreen(new MonitorScreen(p));
                return;
            }
        }
        if (mc.player != null) mc.player.displayClientMessage(Component.literal("Encoste o monitor em um gabinete."), true);
    }

    /** Abre a tela de um computador que tem monitor proprio (compacto). */
    public static void openScreenAt(BlockPos pos) {
        Minecraft.getInstance().setScreen(new MonitorScreen(pos));
    }

    public static void openPhone() {
        Minecraft.getInstance().setScreen(new PhoneScreen());
    }

    public static void openPage(net.minecraft.world.item.ItemStack stack) {
        Minecraft.getInstance().setScreen(new PageScreen(stack));
    }

    private ClientHooks() {}
}
