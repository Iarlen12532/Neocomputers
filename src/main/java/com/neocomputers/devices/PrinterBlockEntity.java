package com.neocomputers.devices;

import com.neocomputers.core.blockentity.AddressedBlockEntity;
import com.neocomputers.core.data.PageContent;
import com.neocomputers.core.registry.ModBlockEntities;
import com.neocomputers.core.registry.ModDataComponents;
import com.neocomputers.core.registry.ModItems;
import com.neocomputers.vm.Component;
import com.neocomputers.vm.components.PrinterComponent;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Impressora: papel entra pela mao (clique com papel), paginas saem com clique vazio. */
public class PrinterBlockEntity extends AddressedBlockEntity implements ComponentProvider {
    public static final int MAX_PAPER = 64, MAX_QUEUE = 8;

    private volatile int paper;
    private final ItemStackHandler output = new ItemStackHandler(8) {
        @Override protected void onContentsChanged(int slot) { setChanged(); }
    };
    private final ConcurrentLinkedQueue<PageContent> jobs = new ConcurrentLinkedQueue<>();

    public PrinterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.PRINTER.get(), pos, state);
    }

    public int paper() { return paper; }
    public int queued() { return jobs.size(); }

    /** Thread-safe: chamado pela VM Lua. */
    public boolean enqueue(PageContent page) {
        if (jobs.size() >= MAX_QUEUE) return false;
        jobs.add(page);
        return true;
    }

    public int addPaper(int n) {
        int add = Math.min(n, MAX_PAPER - paper);
        if (add > 0) { paper += add; setChanged(); }
        return add;
    }

    @Override
    public Component createComponent(String machineAddress) { return new PrinterComponent(machineAddress, this); }

    /** Entrega as paginas prontas ao jogador. Retorna quantas. */
    public int takeOutput(net.minecraft.world.entity.player.Player player) {
        int n = 0;
        for (int i = 0; i < output.getSlots(); i++) {
            ItemStack st = output.extractItem(i, 64, false);
            if (!st.isEmpty()) { n += st.getCount(); player.getInventory().placeItemBackInInventory(st); }
        }
        return n;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, PrinterBlockEntity be) {
        if (level.getGameTime() % 20 != 0 || be.paper <= 0 || be.jobs.isEmpty()) return;
        ItemStack page = new ItemStack(ModItems.PRINTED_PAGE.get());
        PageContent job = be.jobs.peek();
        page.set(ModDataComponents.PAGE.get(), job);
        if (!ItemHandlerHelper.insertItem(be.output, page.copy(), true).isEmpty()) return; // saida cheia
        ItemHandlerHelper.insertItem(be.output, page, false);
        be.jobs.poll();
        be.paper--;
        be.setChanged();
    }

    public void dropContents(Level level, BlockPos pos) {
        for (int i = 0; i < output.getSlots(); i++) {
            ItemStack st = output.getStackInSlot(i);
            if (!st.isEmpty()) Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, st.copy());
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.putInt("paper", paper);
        tag.put("out", output.serializeNBT(lookup));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        paper = tag.getInt("paper");
        if (tag.contains("out")) output.deserializeNBT(lookup, tag.getCompound("out"));
    }
}
