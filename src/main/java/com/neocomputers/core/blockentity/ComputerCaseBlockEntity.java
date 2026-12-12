package com.neocomputers.core.blockentity;

import com.neocomputers.core.data.EepromContent;
import com.neocomputers.core.inventory.CaseInventory;
import com.neocomputers.core.item.ComponentItem;
import com.neocomputers.core.registry.ModBlockEntities;
import com.neocomputers.core.registry.ModBlocks;
import com.neocomputers.core.registry.ModDataComponents;
import com.neocomputers.core.block.PrinterBlock;
import com.neocomputers.devices.ComponentProvider;
import com.neocomputers.network.FrameCodec;
import com.neocomputers.network.FramePayload;
import com.neocomputers.vm.EepromData;
import com.neocomputers.vm.LuaMachine;
import com.neocomputers.vm.ScreenBuffer;
import com.neocomputers.vm.components.EepromComponent;
import com.neocomputers.vm.components.GpuComponent;
import com.neocomputers.vm.components.InternetComponent;
import com.neocomputers.storage.DiskStore;
import com.neocomputers.storage.DiskVolume;
import com.neocomputers.vm.components.ModemComponent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Gabinete: hospeda a maquina Lua. Pecas (CPU, RAM, placa de video, EEPROM) ficam nos slots.
 * O computador compacto herda desta classe e sobrescreve as partes fixas.
 */
public class ComputerCaseBlockEntity extends AddressedBlockEntity {
    public record Spec(double budget, int memoryKb, int maxW, int maxH, boolean gpu) {}

    protected final CaseInventory inv = new CaseInventory(this);
    protected final EepromData eeprom = new EepromData();
    protected final ScreenBuffer screen = new ScreenBuffer(160, 100);
    private LuaMachine machine;
    private boolean powered;

    public ComputerCaseBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.COMPUTER_CASE.get(), pos, state);
    }

    protected ComputerCaseBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public CaseInventory inventory() { return inv; }
    public boolean isPowered() { return powered; }

    // ----- partes (o compacto sobrescreve) -----
    protected int missingMask() {
        return (inv.cpuTier() == 0 ? 1 : 0) | (inv.memoryKb() == 0 ? 2 : 0) | (inv.hasEeprom() ? 0 : 4);
    }

    protected Spec spec() {
        int[] g = ComponentItem.gpuMax(inv.gpuTier());
        return new Spec(ComponentItem.cpuMultiplier(inv.cpuTier()), inv.memoryKb(), g[0], g[1], inv.gpuTier() > 0);
    }

    protected boolean usesEepromItem() { return true; }
    protected boolean wantsFrames(ServerLevel level) { return hasMonitor(level); }

    // ----- EEPROM (item) -----
    private void loadEepromFromItem() {
        if (!usesEepromItem()) return;
        EepromContent c = inv.getStackInSlot(CaseInventory.EEPROM).get(ModDataComponents.EEPROM.get());
        eeprom.code = c == null ? "" : c.code();
        eeprom.label = c == null ? "EEPROM" : c.label();
        eeprom.data = c == null ? "" : c.data();
    }

    private void saveEepromToItem() {
        if (!usesEepromItem()) return;
        ItemStack st = inv.getStackInSlot(CaseInventory.EEPROM);
        if (st.isEmpty()) return;
        st.set(ModDataComponents.EEPROM.get(), new EepromContent(eeprom.code, eeprom.label, eeprom.data));
        setChanged();
    }

    /** Grava codigo na EEPROM (comando /nc eeprom). Retorna false se nao ha EEPROM. */
    public boolean flashEeprom(String code) {
        if (!usesEepromItem()) { eeprom.code = code; setChanged(); return true; }
        ItemStack st = inv.getStackInSlot(CaseInventory.EEPROM);
        if (st.isEmpty()) return false;
        EepromContent old = st.get(ModDataComponents.EEPROM.get());
        st.set(ModDataComponents.EEPROM.get(),
                new EepromContent(code, old == null ? "EEPROM" : old.label(), old == null ? "" : old.data()));
        setChanged();
        return true;
    }

    // ----- maquina -----
    private LuaMachine machine() {
        if (machine == null) machine = new LuaMachine(getAddress().toString());
        return machine;
    }

    /** Dados sincronizados com a interface: 0 = ligado, 1 = estado da VM, 2 = pecas faltando (bits). */
    public ContainerData menuData() {
        return new ContainerData() {
            @Override public int get(int i) {
                return switch (i) {
                    case 0 -> powered ? 1 : 0;
                    case 1 -> machine == null ? 0 : machine.state().ordinal();
                    default -> missingMask();
                };
            }
            @Override public void set(int i, int v) { }
            @Override public int getCount() { return 3; }
        };
    }

    public void togglePower(ServerPlayer player) {
        if (powered) powerOff(); else powerOn();
    }

    public void powerOn() {
        if (powered || missingMask() != 0) return;
        powered = true;
        machine().reset();
        setChanged();
    }

    public void powerOff() {
        if (!powered) return;
        powered = false;
        machine().stop();
        setChanged();
    }

    /** Envia um sinal ao Lua; retorna false se o computador esta desligado. */
    public boolean pushSignal(Object... args) {
        if (!powered || machine == null || !machine.isRunning()) return false;
        machine.pushSignal(args);
        return true;
    }

    private void startMachine(ServerLevel level) {
        LuaMachine m = machine();
        Spec sp = spec();
        loadEepromFromItem();
        String addr = getAddress().toString();
        m.reset();
        m.clearComponents();
        m.addComponent(new EepromComponent(addr, eeprom));
        screen.configure(sp.maxW(), sp.maxH());
        if (sp.gpu()) m.addComponent(new GpuComponent(addr, screen));
        addStorage(level, m, addr);
        m.addComponent(new InternetComponent(addr));
        String net = routerNetwork(level);
        if (net != null) m.addComponent(new ModemComponent(m, addr, net, com.neocomputers.phone.PhoneManager.NET)); // roteador tambem liga a rede dos celulares
        for (Direction d : Direction.values()) {
            BlockPos np = getBlockPos().relative(d);
            BlockEntity nbe = level.getBlockEntity(np);
            BlockState nst = level.getBlockState(np);
            if (nbe == null && nst.getBlock() instanceof PrinterBlock && nst.getValue(PrinterBlock.HALF) == DoubleBlockHalf.UPPER) {
                nbe = level.getBlockEntity(np.below()); // impressora alta: a metade de cima conta como a de baixo
            }
            if (nbe instanceof ComponentProvider cp) {
                m.addComponent(cp.createComponent(addr));
            }
        }
        applyGrid(level, m, sp);
        screen.clear(0);
        m.startWithFallback(eeprom.codeOrDefault(), com.neocomputers.vm.DefaultBios.CODE, level.getGameTime());
    }

    /** HD/SSD dos slots (cada um e uma pasta no mundo) + /tmp limpo a cada boot. */
    /** Discos extras (servidores: placas de armazenamento). */
    protected java.util.List<ItemStack> extraDisks() { return java.util.List.of(); }

    private void addStorage(ServerLevel level, LuaMachine m, String addr) {
        java.util.List<ItemStack> disks = new java.util.ArrayList<>();
        disks.add(inv.getStackInSlot(CaseInventory.HD0));
        disks.add(inv.getStackInSlot(CaseInventory.HD1));
        disks.addAll(extraDisks());
        for (ItemStack st : disks) {
            if (!(st.getItem() instanceof ComponentItem ci) || ci.kind() != ComponentItem.Kind.STORAGE) continue;
            String id = st.get(ModDataComponents.DISK.get());
            if (id == null || !DiskStore.validId(id)) {
                id = java.util.UUID.randomUUID().toString();
                st.set(ModDataComponents.DISK.get(), id);
                setChanged();
            }
            try {
                m.addComponent(new DiskVolume(id, DiskStore.disk(level.getServer(), id),
                        ComponentItem.storageBytes(ci.tier()), ComponentItem.storageName(ci.tier())));
            } catch (RuntimeException e) {
                com.neocomputers.NeoComputers.LOGGER.warn("Disco {} indisponivel: {}", id, e.toString());
            }
        }
        try {
            m.addComponent(DiskVolume.tmp(addr, DiskStore.tmp(level.getServer(), addr), 512L << 10));
        } catch (RuntimeException e) {
            com.neocomputers.NeoComputers.LOGGER.warn("/tmp indisponivel: {}", e.toString());
        }
    }

    private List<BlockPos> neighborPositions() {
        List<BlockPos> list = new ArrayList<>(6);
        for (Direction d : Direction.values()) list.add(getBlockPos().relative(d));
        return list;
    }

    /** Aplica velocidade/memoria/threads a maquina. Servidores sobrescrevem (cluster e refrigeracao). */
    protected void applyGrid(ServerLevel level, LuaMachine m, Spec sp) {
        m.budgetMultiplier = sp.budget();
        m.totalMemoryKb = sp.memoryKb();
        m.threads = 1;
    }

    /** Texto do comando /nc grid. */
    public String gridInfo(ServerLevel level) {
        return "Isto nao e um servidor. So servidores formam clusters (placa de enlace + cabo de dados).";
    }

    /** Identificador do grupo de roteadores encostados (flood fill), ou null. */
    private String routerNetwork(ServerLevel level) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> q = new ArrayDeque<>();
        for (Direction d : Direction.values()) {
            BlockPos p = getBlockPos().relative(d);
            if (level.getBlockState(p).is(ModBlocks.ROUTER.get()) && seen.add(p)) q.add(p);
        }
        if (q.isEmpty()) return null;
        long min = Long.MAX_VALUE;
        while (!q.isEmpty() && seen.size() < 128) {
            BlockPos p = q.poll();
            min = Math.min(min, p.asLong());
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (level.getBlockState(n).is(ModBlocks.ROUTER.get()) && seen.add(n)) q.add(n);
            }
        }
        return level.dimension().location() + ":" + min;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ComputerCaseBlockEntity be) {
        if (level instanceof ServerLevel sl) be.tickServer(sl);
    }

    private boolean hasMonitor(ServerLevel level) {
        for (Direction d : Direction.values()) {
            if (level.getBlockEntity(getBlockPos().relative(d)) instanceof MonitorBlockEntity) return true;
        }
        return false;
    }

    private void tickServer(ServerLevel level) {
        LuaMachine m = machine();
        long t = level.getGameTime();
        if (powered && missingMask() != 0) { powered = false; m.stop(); setChanged(); }
        if (powered) {
            switch (m.state()) {
                case NEW -> startMachine(level);
                case STOPPED -> {
                    if (m.consumeReboot()) m.reset();
                    else { powered = false; setChanged(); }
                }
                case CRASHED -> { powered = false; setChanged(); }
                default -> { }
            }
        }
        if (powered && t % 100 == 0 && m.isRunning()) applyGrid(level, m, spec());
        m.tick(t);

        String line;
        while ((line = m.pollOutput()) != null) {
            Component msg = Component.literal("[NC " + getAddress().toString().substring(0, 4) + "] " + line);
            for (ServerPlayer p : level.players()) {
                if (p.blockPosition().closerThan(getBlockPos(), 32)) p.sendSystemMessage(msg);
            }
        }

        boolean due = (screen.isDirty() && t % 3 == 0) || t % 40 == 0;
        if (due && powered && wantsFrames(level)) sendFrame(level);

        if (eeprom.dirty) { eeprom.dirty = false; saveEepromToItem(); }
    }

    private void sendFrame(ServerLevel level) {
        List<ServerPlayer> near = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            if (p.blockPosition().closerThan(getBlockPos(), 48)) near.add(p);
        }
        if (near.isEmpty()) return;
        ScreenBuffer.Snapshot s = screen.snapshot();
        screen.clearDirty();
        byte[] z = FrameCodec.compress(s);
        if (z.length > FrameCodec.MAX_PACKET) return;      // imagem incompressivel demais: nao arrisca estourar o limite do pacote
        FramePayload payload = new FramePayload(getBlockPos(), s.w(), s.h(), z);
        for (ServerPlayer p : near) PacketDistributor.sendToPlayer(p, payload);
    }

    public void dropContents(Level level, BlockPos pos) {
        for (int i = 0; i < inv.getSlots(); i++) {
            ItemStack st = inv.getStackInSlot(i);
            if (!st.isEmpty()) Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, st.copy());
        }
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (machine != null) machine.stop();
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        if (machine != null) machine.stop();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.putBoolean("powered", powered);
        tag.put("inv", inv.serializeNBT(lookup));
        tag.putString("eepromCode", eeprom.code);
        tag.putString("eepromLabel", eeprom.label);
        tag.putString("eepromData", eeprom.data);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        powered = tag.getBoolean("powered");
        if (tag.contains("inv")) inv.deserializeNBT(lookup, tag.getCompound("inv"));
        eeprom.code = tag.getString("eepromCode");
        if (tag.contains("eepromLabel")) eeprom.label = tag.getString("eepromLabel");
        eeprom.data = tag.getString("eepromData");
    }
}
