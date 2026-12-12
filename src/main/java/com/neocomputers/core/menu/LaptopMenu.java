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

/** Parte interna do notebook: processador, placa de video e disco (HD/SSD), botao de ligar e o inventario do jogador. */
public class LaptopMenu extends AbstractContainerMenu {
    /** Slots do notebook na ordem do menu: CPU, placa de video, disco, 2 pentes de memoria. */
    public static final int[] PART = {CaseInventory.CPU, CaseInventory.CARD0, CaseInventory.HD0, CaseInventory.MEM0, CaseInventory.MEM1};
    public static final int[] PART_X = {26, 62, 98, 26, 62};
    public static final int[] PART_Y = {32, 32, 32, 58, 58};
    public static final int PARTS = 5;

    private final BlockPos pos;
    private final ContainerData data;

    /** Cliente. */
    public LaptopMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, buf.readBlockPos(), new SimpleContainerData(3), new CaseInventory(null));
    }

    /** Servidor. */
    public LaptopMenu(int id, Inventory inv, BlockPos pos, ContainerData data, CaseInventory parts) {
        super(ModMenus.LAPTOP.get(), id);
        this.pos = pos;
        this.data = data;
        addDataSlots(data);
        for (int i = 0; i < PARTS; i++) addSlot(new SlotItemHandler(parts, PART[i], PART_X[i], PART_Y[i]));
        for (int r = 0; r < 3; r++)
            for (int c = 0; c < 9; c++)
                addSlot(new Slot(inv, c + r * 9 + 9, 8 + c * 18, 84 + r * 18));
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, 142));
    }

    public BlockPos pos() { return pos; }
    public boolean isOn() { return data.get(0) == 1; }
    public int state() { return data.get(1); }
    public boolean missingCpu() { return (data.get(2) & 1) != 0; }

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
        boolean ok = index < PARTS ? moveItemStackTo(st, PARTS, slots.size(), true) : moveItemStackTo(st, 0, PARTS, false);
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
