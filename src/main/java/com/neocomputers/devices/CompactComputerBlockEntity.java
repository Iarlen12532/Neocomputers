package com.neocomputers.devices;

import com.neocomputers.core.blockentity.ComputerCaseBlockEntity;
import com.neocomputers.core.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** Computador compacto: pecas fixas (CPU tier 2, 512 KB, GPU tier 2) e tela propria. */
public class CompactComputerBlockEntity extends ComputerCaseBlockEntity {
    public CompactComputerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.COMPACT_COMPUTER.get(), pos, state);
    }

    @Override protected int missingMask() { return 0; }
    @Override protected Spec spec() { return new Spec(2.0, 512, 320, 200, true); }
    @Override protected boolean usesEepromItem() { return false; }
    @Override protected boolean wantsFrames(ServerLevel level) { return true; }
}
