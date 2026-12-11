package com.neocomputers.core.menu;

import com.neocomputers.core.blockentity.ComputerCaseBlockEntity;
import com.neocomputers.core.inventory.CaseInventory;
import com.neocomputers.core.inventory.ServerInventory;
import com.neocomputers.core.registry.ModBlocks;
import com.neocomputers.core.registry.ModMenus;
import com.neocomputers.datacenter.ServerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.SlotItemHandler;

/** Interface do servidor: 4 placas empilhadas (uma por linha), chips por placa, EEPROM e botao de energia. */
public class ServerMenu extends AbstractContainerMenu {
    public static final int SERVER_SLOTS = ServerInventory.SIZE + 2;   // placas + chips + EEPROM + disco
    public static final int ROW_Y0 = 20, ROW_H = 22;

    private final BlockPos pos;
    private final ContainerData data;
    private final ServerInventory parts;

    /** Cliente. */
    public ServerMenu(int id, Inventory inv, RegistryFriendlyByteBuf buf) {
        this(id, inv, buf.readBlockPos(), new SimpleContainerData(5), new ServerInventory(null), new CaseInventory(null));
    }

    public ServerMenu(int id, Inventory inv, BlockPos pos, ContainerData data, ServerInventory parts, CaseInventory eeprom) {
        super(ModMenus.SERVER.get(), id);
        this.pos = pos;
        this.data = data;
        this.parts = parts;
        for (int b = 0; b < ServerInventory.BOARDS; b++) {
            addSlot(new BoardSlot(parts, b, 8, ROW_Y0 + b * ROW_H));
        }
        for (int b = 0; b < ServerInventory.BOARDS; b++) {
            for (int k = 0; k < ServerInventory.CHIPS; k++) {
                int x = k == ServerInventory.CPU ? 34 : k == ServerInventory.GPU ? 134 : 56 + (k - 1) * 18;
                addSlot(new ChipSlot(parts, b, k, x, ROW_Y0 + b * ROW_H));
            }
        }
        addSlot(new SlotItemHandler(eeprom, CaseInventory.EEPROM, 152, ROW_Y0));
        addSlot(new SlotItemHandler(eeprom, CaseInventory.HD0, 152, ROW_Y0 + ROW_H));
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) addSlot(new Slot(inv, 9 + r * 9 + c, 8 + c * 18, 132 + r * 18));
        }
        for (int c = 0; c < 9; c++) addSlot(new Slot(inv, c, 8 + c * 18, 190));
        addDataSlots(data);
    }

    public BlockPos pos() { return pos; }
    public ServerInventory parts() { return parts; }
    public boolean powered() { return data.get(0) != 0; }
    public int vmState() { return data.get(1); }
    public int missing() { return data.get(2); }
    public int cooling() { return data.get(3); }
    public int cluster() { return data.get(4); }

    /** Placa: so sai se nao tiver chips nela. */
    private static class BoardSlot extends SlotItemHandler {
        private final ServerInventory si;
        private final int board;
        BoardSlot(ServerInventory si, int board, int x, int y) { super(si, board, x, y); this.si = si; this.board = board; }
        @Override public boolean mayPickup(Player p) { return !si.rowHasChips(board); }
    }

    /** Chip: so aparece/aceita quando a placa daquela linha libera este slot. */
    public static class ChipSlot extends SlotItemHandler {
        private final ServerInventory si;
        public final int board, k;
        ChipSlot(ServerInventory si, int board, int k, int x, int y) {
            super(si, ServerInventory.chipSlot(board, k), x, y);
            this.si = si; this.board = board; this.k = k;
        }
        @Override public boolean isActive() { return si.chipEnabled(board, k); }
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == 0 && player instanceof ServerPlayer sp && sp.level().getBlockEntity(pos) instanceof ComputerCaseBlockEntity be) {
            be.togglePower(sp);
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack copy = ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack st = slot.getItem();
            copy = st.copy();
            if (index < SERVER_SLOTS) {
                if (!moveItemStackTo(st, SERVER_SLOTS, slots.size(), true)) return ItemStack.EMPTY;
            } else if (!moveItemStackTo(st, 0, SERVER_SLOTS, false)) {
                return ItemStack.EMPTY;
            }
            if (st.isEmpty()) slot.setByPlayer(ItemStack.EMPTY); else slot.setChanged();
        }
        return copy;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.level().getBlockState(pos).is(ModBlocks.SERVER.get())
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64;
    }

    /** A porta fecha quando a interface fecha. */
    @Override
    public void removed(Player player) {
        super.removed(player);
        Level level = player.level();
        if (!level.isClientSide) {
            BlockState st = level.getBlockState(pos);
            if (st.getBlock() instanceof ServerBlock && st.getValue(ServerBlock.OPEN)) {
                level.setBlock(pos, st.setValue(ServerBlock.OPEN, false), 3);
                level.playSound(null, pos, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.6f, 1.25f);
            }
        }
    }
}
