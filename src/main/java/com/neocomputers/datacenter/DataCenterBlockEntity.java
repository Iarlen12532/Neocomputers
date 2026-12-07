package com.neocomputers.datacenter;

import com.neocomputers.core.NCConfig;
import com.neocomputers.core.registry.ModBlockEntities;
import com.neocomputers.core.registry.ModSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** Data center: guarda uma bateria (FE) e diz se esta ativo. Energia so e exigida se a config mandar. */
public class DataCenterBlockEntity extends BlockEntity {
    private static final class Battery extends EnergyStorage {
        Battery() { super(100_000, 5_000, 0); }
        int consume(int n) { int x = Math.min(energy, n); energy -= x; return x; }
        void set(int e) { energy = Math.max(0, Math.min(capacity, e)); }
    }

    private final Battery battery = new Battery();
    private volatile boolean active = true;

    public DataCenterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DATA_CENTER.get(), pos, state);
    }

    public boolean isActive() { return active; }

    /** Som ambiente do rack: zumbido dos coolers (3,2 s) e cliques de disco ao acaso. */
    private void ambient(Level level, BlockPos pos) {
        if (!active) return;
        long t = level.getGameTime() + (pos.asLong() & 31);
        if (t % 64 == 0) level.playSound(null, pos, ModSounds.RACK_HUM.get(), SoundSource.BLOCKS, 0.5f, 1.0f);
        if (t % 20 == 0 && level.random.nextInt(6) == 0)
            level.playSound(null, pos, ModSounds.HDD_SEEK.get(), SoundSource.BLOCKS, 0.4f, 0.9f + level.random.nextFloat() * 0.2f);
    }
    public IEnergyStorage energyStorage() { return battery; }

    public static void serverTick(Level level, BlockPos pos, BlockState state, DataCenterBlockEntity be) {
        be.ambient(level, pos);
        if (!NCConfig.DC_REQUIRE_ENERGY.get()) { be.active = true; return; }
        int cost = NCConfig.DC_ENERGY_PER_TICK.get();
        boolean ok = be.battery.consume(cost) >= cost;
        if (ok != be.active) { be.active = ok; be.setChanged(); }
        else if (level.getGameTime() % 20 == 0) be.setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.saveAdditional(tag, lookup);
        tag.putInt("energy", battery.getEnergyStored());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider lookup) {
        super.loadAdditional(tag, lookup);
        battery.set(tag.getInt("energy"));
    }
}
