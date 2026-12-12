package com.neocomputers.core.inventory;

import com.neocomputers.core.item.ComponentItem;
import com.neocomputers.core.item.ServerBoardItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Slots do servidor: 4 placas empilhadas + 6 chips por placa (24).
 * Chip 0 = CPU, 1..4 = memoria, 5 = placa de video. Cada tipo de placa libera so alguns desses slots.
 */
public class ServerInventory extends ItemStackHandler {
    public static final int BOARDS = 4, CHIPS = 6, SIZE = BOARDS + BOARDS * CHIPS;
    public static final int CPU = 0, RAM0 = 1, RAM_COUNT = 4, GPU = 5;
    private final BlockEntity be;

    public ServerInventory(BlockEntity be) { super(SIZE); this.be = be; }

    public static int chipSlot(int board, int k) { return BOARDS + board * CHIPS + k; }

    public ServerBoardItem.Kind boardKind(int board) {
        return getStackInSlot(board).getItem() instanceof ServerBoardItem sb ? sb.kind() : null;
    }

    public boolean chipEnabled(int board, int k) {
        ServerBoardItem.Kind kind = boardKind(board);
        if (kind == null) return false;
        return switch (kind) {
            case COMPUTE -> k <= RAM0 + RAM_COUNT - 1;
            case GRAPHICS -> k == GPU;
            case LINK -> false;
            case STORAGE -> k >= RAM0 && k < RAM0 + RAM_COUNT;      // 4 slots de disco
        };
    }

    public boolean rowHasChips(int board) {
        for (int k = 0; k < CHIPS; k++) if (!getStackInSlot(chipSlot(board, k)).isEmpty()) return true;
        return false;
    }

    @Override
    public boolean isItemValid(int slot, ItemStack st) {
        if (slot < BOARDS) return st.getItem() instanceof ServerBoardItem;
        int idx = slot - BOARDS, b = idx / CHIPS, k = idx % CHIPS;
        if (!(st.getItem() instanceof ComponentItem ci) || !chipEnabled(b, k)) return false;
        if (boardKind(b) == ServerBoardItem.Kind.STORAGE) return ci.kind() == ComponentItem.Kind.STORAGE;
        return switch (k) {
            case CPU -> ci.kind() == ComponentItem.Kind.CPU;
            case GPU -> ci.kind() == ComponentItem.Kind.GPU;
            default -> ci.kind() == ComponentItem.Kind.MEMORY;
        };
    }

    @Override public int getSlotLimit(int slot) { return 1; }

    @Override
    protected void onContentsChanged(int slot) { if (be != null) be.setChanged(); }

    private int tier(int slot) { return getStackInSlot(slot).getItem() instanceof ComponentItem ci ? ci.tier() : 0; }

    /** Soma dos multiplicadores de CPU das placas de computacao. */
    public double cpuBudget() {
        double s = 0;
        for (int b = 0; b < BOARDS; b++) {
            if (boardKind(b) == ServerBoardItem.Kind.COMPUTE) s += ComponentItem.cpuMultiplier(tier(chipSlot(b, CPU)));
        }
        return s;
    }

    /** Placas de computacao que tem CPU. */
    public int computeBoards() {
        int n = 0;
        for (int b = 0; b < BOARDS; b++) {
            if (boardKind(b) == ServerBoardItem.Kind.COMPUTE && tier(chipSlot(b, CPU)) > 0) n++;
        }
        return n;
    }

    public int memoryKb() {
        int kb = 0;
        for (int b = 0; b < BOARDS; b++) {
            if (boardKind(b) != ServerBoardItem.Kind.COMPUTE) continue;
            for (int r = 0; r < RAM_COUNT; r++) kb += ComponentItem.memoryKb(tier(chipSlot(b, RAM0 + r)));
        }
        return kb;
    }

    public int gpuTier() {
        int t = 0;
        for (int b = 0; b < BOARDS; b++) {
            if (boardKind(b) == ServerBoardItem.Kind.GRAPHICS) t = Math.max(t, tier(chipSlot(b, GPU)));
        }
        return t;
    }

    /** Discos (HD/SSD) das placas de armazenamento. */
    public java.util.List<ItemStack> storageStacks() {
        java.util.List<ItemStack> l = new java.util.ArrayList<>();
        for (int b = 0; b < BOARDS; b++) {
            if (boardKind(b) != ServerBoardItem.Kind.STORAGE) continue;
            for (int r = 0; r < RAM_COUNT; r++) {
                ItemStack st = getStackInSlot(chipSlot(b, RAM0 + r));
                if (st.getItem() instanceof ComponentItem ci && ci.kind() == ComponentItem.Kind.STORAGE) l.add(st);
            }
        }
        return l;
    }

    public boolean hasLink() {
        for (int b = 0; b < BOARDS; b++) if (boardKind(b) == ServerBoardItem.Kind.LINK) return true;
        return false;
    }

    /** 0 = vazio, 1 = computacao, 2 = grafica, 3 = enlace (para o renderer). */
    public int[] kinds() {
        int[] k = new int[BOARDS];
        for (int b = 0; b < BOARDS; b++) {
            ServerBoardItem.Kind kind = boardKind(b);
            k[b] = kind == null ? 0 : kind.ordinal() + 1;
        }
        return k;
    }
}
