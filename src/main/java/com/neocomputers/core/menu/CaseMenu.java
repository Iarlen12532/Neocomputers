package com.neocomputers.core.menu;

import com.neocomputers.core.blockentity.ComputerCaseBlockEntity;
import com.neocomputers.core.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Interface do gabinete (estilo OpenComputers): botao de ligar + inventario do jogador. */
public class CaseMenu extends AbstractContainerMenu {
    private final BlockPos pos;
    private final ContainerData data;

    /** Cliente. */
    public CaseMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, buf.readBlockPos(), new SimpleContainerData(2));
    }

    /** Servidor. */
    public CaseMenu(int id, Inventory inv, BlockPos pos, ContainerData data) {
        super(ModMenus.CASE.get(), id);
        this.pos = pos;
        this.data = data;
        addDataSlots(data);
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++)
                addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 84 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, 142));
    }

    public BlockPos pos() { return pos; }
    public boolean isOn() { return data.get(0) == 1; }
    /** 0 = novo, 1 = rodando, 2 = parado, 3 = erro (ordem de LuaMachine.State). */
    public int state() { return data.get(1); }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == 0 && player instanceof ServerPlayer sp
                && sp.level().getBlockEntity(pos) instanceof ComputerCaseBlockEntity be) {
            be.togglePower(sp);
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) { return ItemStack.EMPTY; }

    @Override
    public boolean stillValid(Player player) {
        return player.distanceToSqr(pos.getCenter()) <= 64.0
                && player.level().getBlockEntity(pos) instanceof ComputerCaseBlockEntity;
    }
}
