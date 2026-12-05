package com.neocomputers.core.blockentity;

import com.neocomputers.core.registry.ModBlockEntities;
import com.neocomputers.vm.EepromData;
import com.neocomputers.vm.LuaMachine;
import com.neocomputers.vm.components.EepromComponent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Gabinete: hospeda a maquina Lua (Fase 2). Sem tela ainda: a saida vai pro chat. */
public class ComputerCaseBlockEntity extends AddressedBlockEntity {
    private final EepromData eeprom = new EepromData();
    private LuaMachine machine;
    private boolean powered;

    public ComputerCaseBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.COMPUTER_CASE.get(), pos, state);
    }

    public EepromData eeprom() { return eeprom; }
    public boolean isPowered() { return powered; }

    private LuaMachine machine() {
        if (machine == null) {
            machine = new LuaMachine(getAddress().toString());
            machine.addComponent(new EepromComponent(getAddress().toString(), eeprom));
        }
        return machine;
    }

    public void togglePower(ServerPlayer player) {
        LuaMachine m = machine();
        if (powered) {
            powered = false;
            m.stop();
            player.sendSystemMessage(Component.literal("[NC] Desligado."));
        } else {
            powered = true;
            m.reset();
            player.sendSystemMessage(Component.literal("[NC] Ligando..."));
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

    private void tickServer(ServerLevel level) {
        LuaMachine m = machine();
        if (powered) {
            switch (m.state()) {
                case NEW -> m.start(eeprom.codeOrDefault(), level.getGameTime());
                case STOPPED -> {
                    if (m.consumeReboot()) m.reset();
                    else { powered = false; setChanged(); }
                }
                case CRASHED -> { powered = false; setChanged(); }
                default -> { }
            }
        }
        m.tick(level.getGameTime());

        String line;
        while ((line = m.pollOutput()) != null) {
            Component msg = Component.literal("[NC " + getAddress().toString().substring(0, 4) + "] " + line);
            for (ServerPlayer p : level.players()) {
                if (p.blockPosition().closerThan(getBlockPos(), 32)) p.sendSystemMessage(msg);
            }
        }
        if (eeprom.dirty) { eeprom.dirty = false; setChanged(); }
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
