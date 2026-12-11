package com.neocomputers.core.menu;

import com.neocomputers.core.blockentity.ComputerCaseBlockEntity;
import com.neocomputers.core.inventory.CaseInventory;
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
import net.neoforged.neoforge.items.SlotItemHandler;

/** Interface do gabinete (estilo OpenComputers): slots de pecas + botao de ligar. */
public class CaseMenu extends AbstractContainerMenu {
    /** Posicoes dos slots de peca (x, y), na ordem de CaseInventory. */
    public static final int[][] PART_SLOTS = {{8, 16}, {8, 34}, {8, 52}, {44, 16}, {44, 34}, {44, 52}, {80, 16}, {80, 34}, {80, 52}};

    private final BlockPos pos;
    private final ContainerData data;

    /** Cliente. */
    public CaseMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, buf.readBlockPos(), new SimpleContainerData(3), new CaseInventory(null));
    }

    /** Servidor. */
    public CaseMenu(int id, Inventory inv, BlockPos pos, ContainerData data, CaseInventory parts) {
        super(ModMenus.CASE.get(), id);
        this.pos = pos;
        this.data = data;
        addDataSlots(data);
        for (int i = 0; i < CaseInventory.SIZE; i++)
            addSlot(new SlotItemHandler(parts, i, PART_SLOTS[i][0], PART_SLOTS[i][1]));
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++)
                addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 84 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, 142));
    }

    public BlockPos pos() { return pos; }
    public boolean isOn() { return data.get(0) == 1; }
    /** 0 = novo, 1 = rodando, 2 = parado, 3 = erro (ordem de LuaMachine.State). */
    public int state() { return data.get(1); }
    /** Bits: 1 = falta CPU, 2 = falta RAM, 4 = falta EEPROM. */
    public int missing() { return data.get(2); }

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
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (slot == null || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack st = slot.getItem();
        ItemStack copy = st.copy();
        boolean ok = index < CaseInventory.SIZE
                ? moveItemStackTo(st, CaseInventory.SIZE, slots.size(), true)
                : moveItemStackTo(st, 0, CaseInventory.SIZE, false);
        if (!ok) return ItemStack.EMPTY;
        if (st.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.distanceToSqr(pos.getCenter()) <= 64.0
                && player.level().getBlockEntity(pos) instanceof ComputerCaseBlockEntity;
    }
}
