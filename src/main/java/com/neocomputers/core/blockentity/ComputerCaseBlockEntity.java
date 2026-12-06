package com.neocomputers.core.blockentity;

import com.neocomputers.core.NCConfig;
import com.neocomputers.core.registry.ModBlockEntities;
import com.neocomputers.network.FrameCodec;
import com.neocomputers.network.FramePayload;
import com.neocomputers.vm.EepromData;
import com.neocomputers.vm.LuaMachine;
import com.neocomputers.vm.ScreenBuffer;
import com.neocomputers.vm.components.EepromComponent;
import com.neocomputers.vm.components.GpuComponent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;

/** Gabinete: hospeda a maquina Lua, a EEPROM e o framebuffer da tela (monitores vizinhos mostram). */
public class ComputerCaseBlockEntity extends AddressedBlockEntity {
    private final EepromData eeprom = new EepromData();
    private final ScreenBuffer screen =
            new ScreenBuffer(NCConfig.SCREEN_DEFAULT_WIDTH.get(), NCConfig.SCREEN_DEFAULT_HEIGHT.get());
    private LuaMachine machine;
    private boolean powered;

    public ComputerCaseBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.COMPUTER_CASE.get(), pos, state);
    }

    public EepromData eeprom() { return eeprom; }
    public boolean isPowered() { return powered; }

    private LuaMachine machine() {
        if (machine == null) {
            String addr = getAddress().toString();
            machine = new LuaMachine(addr);
            machine.addComponent(new EepromComponent(addr, eeprom));
            machine.addComponent(new GpuComponent(addr, screen));
        }
        return machine;
    }

    /** Dados sincronizados com a interface (0 = ligado, 1 = estado da VM). */
    public ContainerData menuData() {
        return new ContainerData() {
            @Override public int get(int i) {
                if (i == 0) return powered ? 1 : 0;
                return machine == null ? 0 : machine.state().ordinal();
            }
            @Override public void set(int i, int v) { }
            @Override public int getCount() { return 2; }
        };
    }

    public void togglePower(ServerPlayer player) {
        LuaMachine m = machine();
        if (powered) {
            powered = false;
            m.stop();
        } else {
            powered = true;
            m.reset();
            screen.clear(0);
        }
        setChanged();
    }

    /** Envia um sinal ao Lua; retorna false se o computador esta desligado. */
    public boolean pushSignal(Object... args) {
        if (!powered || machine == null || !machine.isRunning()) return false;
        machine.pushSignal(args);
        return true;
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
        if (powered) {
            switch (m.state()) {
                case NEW -> m.start(eeprom.codeOrDefault(), t);
                case STOPPED -> {
                    if (m.consumeReboot()) m.reset();
                    else { powered = false; setChanged(); }
                }
                case CRASHED -> { powered = false; setChanged(); }
                default -> { }
            }
        }
        m.tick(t);

        String line;
        while ((line = m.pollOutput()) != null) {
            Component msg = Component.literal("[NC " + getAddress().toString().substring(0, 4) + "] " + line);
            for (ServerPlayer p : level.players()) {
                if (p.blockPosition().closerThan(getBlockPos(), 32)) p.sendSystemMessage(msg);
            }
        }

        // Frame: ~6 vezes por segundo quando mudou, e um refresh a cada 2 s.
        boolean due = (screen.isDirty() && t % 3 == 0) || t % 40 == 0;
        if (due && hasMonitor(level)) sendFrame(level);

        if (eeprom.dirty) { eeprom.dirty = false; setChanged(); }
    }

    private void sendFrame(ServerLevel level) {
        List<ServerPlayer> near = new ArrayList<>();
        for (ServerPlayer p : level.players()) {
            if (p.blockPosition().closerThan(getBlockPos(), 48)) near.add(p);
        }
        if (near.isEmpty()) return;
        ScreenBuffer.Snapshot s = screen.snapshot();
        screen.clearDirty();
        FramePayload payload = new FramePayload(getBlockPos(), s.w(), s.h(), FrameCodec.compress(s));
        for (ServerPlayer p : near) PacketDistributor.sendToPlayer(p, payload);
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
        tag.putString("eepromCode", eeprom.code);
        tag.putString("eepromLabel", eeprom.label);
        tag.putString("eepromData", eeprom.data);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        powered = tag.getBoolean("powered");
        eeprom.code = tag.getString("eepromCode");
        if (tag.contains("eepromLabel")) eeprom.label = tag.getString("eepromLabel");
        eeprom.data = tag.getString("eepromData");
    }
}
