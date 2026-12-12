package com.neocomputers.datacenter;

import com.neocomputers.core.NCConfig;
import com.neocomputers.core.blockentity.ComputerCaseBlockEntity;
import com.neocomputers.core.inventory.ServerInventory;
import com.neocomputers.core.item.ComponentItem;
import com.neocomputers.core.registry.ModBlockEntities;
import com.neocomputers.core.registry.ModSounds;
import com.neocomputers.vm.LuaMachine;
import com.neocomputers.vm.MachineManager;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Containers;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Servidor: computador completo com placas empilhadas. Reaproveita a maquina Lua do gabinete (ComputerCaseBlockEntity)
 * mas pega CPU/RAM/GPU das placas. Com placa de enlace, forma cluster com outros servidores ligados por encosto ou cabo.
 */
public class ServerBlockEntity extends ComputerCaseBlockEntity {
    private static final class Battery extends EnergyStorage {
        Battery() { super(100_000, 5_000, 0); }
        int consume(int n) { int x = Math.min(energy, n); energy -= x; return x; }
        void set(int e) { energy = Math.max(0, Math.min(capacity, e)); }
    }

    private final ServerInventory parts = new ServerInventory(this);
    private final Battery battery = new Battery();

    // estado visto pelo renderer (sincronizado)
    private int[] kinds = new int[ServerInventory.BOARDS];
    private boolean on, cooled = true;
    // estado so do servidor
    private double coolingFactor = 1.0;
    private int clusterSize = 1;
    private int lastSync = -1;
    // so no cliente (animacao da porta)
    private float doorProg = -1f, lastAnim = 0f;

    public ServerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SERVER.get(), pos, state);
    }

    public ServerInventory parts() { return parts; }

    @Override
    protected java.util.List<net.minecraft.world.item.ItemStack> extraDisks() { return parts.storageStacks(); }
    public IEnergyStorage energyStorage() { return battery; }
    public int[] boardKinds() { return kinds; }
    public boolean isOn() { return on; }
    public boolean isCooled() { return cooled; }

    public boolean hasLink() { return parts.hasLink(); }
    public double ownBudget() { return parts.cpuBudget(); }
    public int ownRamKb() { return parts.memoryKb(); }
    public int ownBoards() { return parts.computeBoards(); }

    /** A porta aberta passa de 1 bloco para fora. (Sem @Override de proposito.) */
    public AABB getRenderBoundingBox() { return new AABB(worldPosition).inflate(1.0); }

    public float doorProgress(float now, boolean open) {
        if (doorProg < 0f) doorProg = open ? 1f : 0f;
        else {
            float dt = Math.max(0f, Math.min(4f, now - lastAnim));
            doorProg = open ? Math.min(1f, doorProg + dt / 8f) : Math.max(0f, doorProg - dt / 8f);
        }
        lastAnim = now;
        return doorProg;
    }

    // ----- pecas do computador vindas das placas -----
    @Override
    protected int missingMask() {
        return (parts.cpuBudget() <= 0 ? 1 : 0) | (parts.memoryKb() == 0 ? 2 : 0) | (inv.hasEeprom() ? 0 : 4);
    }

    @Override
    protected Spec spec() {
        int[] g = ComponentItem.gpuMax(parts.gpuTier());
        return new Spec(parts.cpuBudget(), parts.memoryKb(), g[0], g[1], parts.gpuTier() > 0);
    }

    /** Cluster + refrigeracao. Sem enlace: roda sozinho (so a refrigeracao conta). */
    @Override
    protected void applyGrid(ServerLevel level, LuaMachine m, Spec sp) {
        GridScanner.Result g = GridScanner.scan(level, getBlockPos());
        double budget = sp.budget();
        int ram = sp.memoryKb();
        int boards = parts.computeBoards();
        int members = 1;
        if (parts.hasLink() && g.linked() > 1) {
            members = Math.max(1, g.poweredLinked());
            double synergy = 1.0 + NCConfig.DC_SYNERGY.get() * (g.linked() - 1);
            double share = NCConfig.DC_SHARE.get() ? 1.0 / members : 1.0;
            budget = g.clusterBudget() * synergy * share;
            ram = (int) Math.min((double) NCConfig.DC_RAM_CAP_KB.get() + sp.memoryKb(), g.clusterRamKb() * share);
            boards = (int) Math.round(g.clusterBoards() * share);
        }
        coolingFactor = g.cooling();
        clusterSize = Math.max(1, g.linked());
        cooled = g.cooled();
        m.budgetMultiplier = budget * g.cooling();
        m.totalMemoryKb = Math.max(sp.memoryKb(), ram);
        m.threads = 1 + boards / 2;
        if (m.threads > 1) MachineManager.ensureThreads(NCConfig.VM_THREADS.get() + m.threads - 1);
    }

    @Override
    public String gridInfo(ServerLevel level) {
        GridScanner.Result g = GridScanner.scan(level, getBlockPos());
        return String.format(Locale.ROOT,
                "Servidor: placas %d | proprio: x%.1f instrucoes, %d KB | rede: %d servidor(es), %d refrigerador(es), refrigeracao %d%% | cluster: %d servidor(es) com enlace (%d ligados)",
                countBoards(), ownBudget(), ownRamKb(), g.servers(), g.coolers(), Math.round(g.cooling() * 100),
                g.linked(), g.poweredLinked());
    }

    private int countBoards() {
        int n = 0;
        for (int k : kinds) if (k != 0) n++;
        return n;
    }

    /** Dados da interface: 0 = ligado, 1 = estado da VM, 2 = pecas faltando, 3 = refrigeracao %, 4 = tamanho do cluster. */
    public ContainerData serverMenuData() {
        ContainerData base = super.menuData();
        return new ContainerData() {
            @Override public int get(int i) {
                return switch (i) {
                    case 3 -> (int) Math.round(coolingFactor * 100);
                    case 4 -> clusterSize;
                    default -> base.get(i);
                };
            }
            @Override public void set(int i, int v) { }
            @Override public int getCount() { return 5; }
        };
    }

    // ----- ticks -----
    public static void tickAll(Level level, BlockPos pos, BlockState state, ServerBlockEntity be) {
        ComputerCaseBlockEntity.serverTick(level, pos, state, be);
        if (NCConfig.DC_REQUIRE_ENERGY.get() && be.isPowered()) {
            int cost = NCConfig.DC_ENERGY_PER_TICK.get();
            if (be.battery.consume(cost) < cost) be.powerOff();
        }
        if (level instanceof ServerLevel sl && (level.getGameTime() + pos.asLong()) % 40 == 0) {
            GridScanner.Result g = GridScanner.scan(sl, pos);
            be.coolingFactor = g.cooling();
            be.clusterSize = Math.max(1, g.linked());
            be.cooled = g.cooled();
        }
        int[] k = be.parts.kinds();
        int sig = (be.isPowered() ? 1 : 0) | (be.cooled ? 2 : 0);
        for (int i = 0; i < k.length; i++) sig |= k[i] << (2 + i * 2);
        if (sig != be.lastSync) {
            be.lastSync = sig;
            be.kinds = k;
            be.on = be.isPowered();
            be.setChanged();
            level.sendBlockUpdated(pos, state, state, Block.UPDATE_CLIENTS);
        }
    }

    /** Cliente: ruidos de rack. */
    public static void clientTick(Level level, BlockPos pos, BlockState state, ServerBlockEntity be) {
        if (!be.on) return;
        RandomSource r = level.random;
        double x = pos.getX() + 0.5, y = pos.getY() + 0.5, z = pos.getZ() + 0.5;
        boolean open = state.hasProperty(ServerBlock.OPEN) && state.getValue(ServerBlock.OPEN);
        long t = level.getGameTime();
        if (((t + pos.asLong()) & 63L) == 0L) {
            level.playLocalSound(x, y, z, ModSounds.RACK_HUM.get(), SoundSource.BLOCKS,
                    open ? 0.5f : 0.3f, 0.95f + r.nextFloat() * 0.1f, false);
        }
        if (r.nextInt(70) == 0) {
            var snd = r.nextBoolean() ? ModSounds.HDD_SEEK.get() : ModSounds.DISK_BEEP.get();
            level.playLocalSound(x, y, z, snd, SoundSource.BLOCKS, open ? 0.5f : 0.25f, 0.9f + r.nextFloat() * 0.2f, false);
        }
        if (!be.cooled && r.nextInt(160) == 0) {
            level.playLocalSound(x, y, z, ModSounds.FAN_OVERHEAT.get(), SoundSource.BLOCKS, 0.3f, 1.0f, false);
        }
    }

    // ----- itens e NBT -----
    @Override
    public void dropContents(Level level, BlockPos pos) {
        super.dropContents(level, pos);
        for (int i = 0; i < parts.getSlots(); i++) {
            ItemStack st = parts.getStackInSlot(i);
            if (!st.isEmpty()) Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, st.copy());
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.put("parts", parts.serializeNBT(lookup));
        tag.putInt("energy", battery.getEnergyStored());
        tag.putIntArray("kinds", kinds);
        tag.putBoolean("on", on);
        tag.putBoolean("cooled", cooled);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        if (tag.contains("parts")) parts.deserializeNBT(lookup, tag.getCompound("parts"));
        battery.set(tag.getInt("energy"));
        int[] k = tag.getIntArray("kinds");
        kinds = k.length == ServerInventory.BOARDS ? k : parts.kinds();
        on = tag.getBoolean("on");
        cooled = !tag.contains("cooled") || tag.getBoolean("cooled");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider lookup) {
        CompoundTag t = new CompoundTag();
        t.putIntArray("kinds", kinds);
        t.putBoolean("on", on);
        t.putBoolean("cooled", cooled);
        return t;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
