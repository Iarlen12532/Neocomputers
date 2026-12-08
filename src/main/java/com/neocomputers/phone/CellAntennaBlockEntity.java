package com.neocomputers.phone;

import com.neocomputers.core.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Registra a antena no SignalRegistry e revalida a altura/ceu a cada 2 s. */
public class CellAntennaBlockEntity extends BlockEntity {
    public CellAntennaBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CELL_ANTENNA.get(), pos, state);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) SignalRegistry.setAntenna(level, worldPosition, SignalRegistry.antennaRange(level, worldPosition));
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && !level.isClientSide) SignalRegistry.setAntenna(level, worldPosition, 0);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, CellAntennaBlockEntity be) {
        if ((level.getGameTime() + pos.asLong()) % 40 == 0) SignalRegistry.setAntenna(level, pos, SignalRegistry.antennaRange(level, pos));
    }
}
