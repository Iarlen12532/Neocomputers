package com.neocomputers.core.inventory;

import com.neocomputers.core.item.ComponentItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Slots do gabinete: 3 placas (GPU), 1 CPU, 2 memorias, 1 EEPROM. */
public class CaseInventory extends ItemStackHandler {
    public static final int CARD0 = 0, CPU = 3, MEM0 = 4, MEM1 = 5, EEPROM = 6, HD0 = 7, HD1 = 8, SIZE = 9;
    private final BlockEntity be;

    public CaseInventory(BlockEntity be) { super(SIZE); this.be = be; }

    @Override
    public boolean isItemValid(int slot, ItemStack st) {
        if (!(st.getItem() instanceof ComponentItem ci)) return false;
        return switch (slot) {
            case 0, 1, 2 -> ci.kind() == ComponentItem.Kind.GPU;
            case CPU -> ci.kind() == ComponentItem.Kind.CPU;
            case MEM0, MEM1 -> ci.kind() == ComponentItem.Kind.MEMORY;
            case EEPROM -> ci.kind() == ComponentItem.Kind.EEPROM;
            case HD0, HD1 -> ci.kind() == ComponentItem.Kind.STORAGE;
            default -> false;
        };
    }

    /** Saves antigos tinham 7 slots: forca o tamanho novo para os itens antigos continuarem no lugar. */
    @Override
    public void deserializeNBT(net.minecraft.core.HolderLookup.Provider provider, net.minecraft.nbt.CompoundTag nbt) {
        net.minecraft.nbt.CompoundTag c = nbt.copy();
        c.putInt("Size", SIZE);
        super.deserializeNBT(provider, c);
    }

    @Override public int getSlotLimit(int slot) { return 1; }

    @Override
    protected void onContentsChanged(int slot) { if (be != null) be.setChanged(); }

    private int tierOf(int slot) {
        return getStackInSlot(slot).getItem() instanceof ComponentItem ci ? ci.tier() : 0;
    }

    public int cpuTier() { return tierOf(CPU); }
    public int memoryKb() { return ComponentItem.memoryKb(tierOf(MEM0)) + ComponentItem.memoryKb(tierOf(MEM1)); }
    public int gpuTier() { return Math.max(tierOf(0), Math.max(tierOf(1), tierOf(2))); }
    public boolean hasEeprom() { return !getStackInSlot(EEPROM).isEmpty(); }
}
