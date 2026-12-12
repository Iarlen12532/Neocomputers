package com.neocomputers.devices;

import com.neocomputers.core.block.CompactComputerBlock;
import com.neocomputers.core.block.LaptopModel;
import com.neocomputers.core.blockentity.ComputerCaseBlockEntity;
import com.neocomputers.core.item.ComponentItem;
import com.neocomputers.core.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Notebook: memoria, placa de video e EEPROM sao fixas (dependem do modelo); o processador fica num slot
 * e pode ser trocado (shift + clique no notebook abre a parte interna).
 */
public class CompactComputerBlockEntity extends ComputerCaseBlockEntity {
    public CompactComputerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.COMPACT_COMPUTER.get(), pos, state);
    }

    public LaptopModel model() {
        return getBlockState().getBlock() instanceof CompactComputerBlock b ? b.model() : LaptopModel.GAMING;
    }

    @Override protected int missingMask() { return inv.cpuTier() == 0 ? 1 : 0; }

    @Override
    protected Spec spec() {
        LaptopModel m = model();
        int[] res = ComponentItem.gpuMax(Math.max(1, inv.gpuTier()));      // sem placa: grafico integrado (tier 1)
        return new Spec(ComponentItem.cpuMultiplier(Math.max(1, inv.cpuTier())), m.memoryKb + inv.memoryKb(), res[0], res[1], true);
    }

    @Override protected boolean usesEepromItem() { return false; }
    @Override protected boolean wantsFrames(ServerLevel level) { return true; }
}
