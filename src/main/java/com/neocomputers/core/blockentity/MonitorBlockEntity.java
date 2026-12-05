package com.neocomputers.core.blockentity;

import com.neocomputers.core.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** Monitor. Na Fase 3 passa a ter o framebuffer 24-bit e o renderer. */
public class MonitorBlockEntity extends AddressedBlockEntity {
    public MonitorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MONITOR.get(), pos, state);
    }
}
