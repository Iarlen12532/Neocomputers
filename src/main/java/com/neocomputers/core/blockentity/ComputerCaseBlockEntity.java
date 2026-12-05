package com.neocomputers.core.blockentity;

import com.neocomputers.core.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Gabinete. Na Fase 2 passa a hospedar a maquina Lua. */
public class ComputerCaseBlockEntity extends AddressedBlockEntity {
    public ComputerCaseBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.COMPUTER_CASE.get(), pos, state);
    }
}
